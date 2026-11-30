#!/bin/bash
# PR を作る前の確認を強制する PreToolUse フック（Bash）。
#
# `gh pr create` を含むコマンドのときだけ動き、次の順で確認する。
#   1. main ブランチ上ではないこと、コミットしていない変更がないこと
#   2. origin/main..HEAD にコミットがあること
#   3. ビルドとユニットテストが通ること（同じ HEAD で一度通れば再実行しない）
#   4. PR に入るコミットと変更ファイルの一覧を見せ、一度止める
#      → エージェントが一覧を確認して同じコマンドをもう一度実行すれば通す
#
# 止めるときは終了コード 2 で終わり、stderr の内容がエージェントに渡る。

set -u

input=$(cat)
command=$(printf '%s' "$input" | jq -r '.tool_input.command // empty')

# gh pr create 以外のコマンドは素通し
if ! printf '%s' "$command" | grep -Eq '(^|[;&|[:space:](])gh[[:space:]]+pr[[:space:]]+create'; then
  exit 0
fi

repo="${CLAUDE_PROJECT_DIR:-$(printf '%s' "$input" | jq -r '.cwd // empty')}"
cd "$repo" || exit 0

block() {
  printf '%s\n' "PR作成前チェックで止めました（.claude/hooks/pre-pr-check.sh）" "$@" \
    "" "※ このコマンドは丸ごと実行されていません。&& や ; でつないだ git push やファイルの書き出し（heredoc など）も行われていないので、再実行の前に必要な部分を確認してください。" >&2
  exit 2
}

branch=$(git rev-parse --abbrev-ref HEAD)
if [ "$branch" = "main" ]; then
  block "main ブランチ上にいます。作業ブランチを最新の origin/main から切ってください。"
fi

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  block "コミットしていない変更があります。PR に含めるならコミットし、不要なら取り消してください。" \
    "$(git status --short --untracked-files=no)"
fi

git fetch --quiet origin main 2>/dev/null

commits=$(git log --oneline origin/main..HEAD)
if [ -z "$commits" ]; then
  block "origin/main..HEAD にコミットがありません。PR にする変更がコミットされているか確認してください。"
fi

head=$(git rev-parse HEAD)
state_dir="$(git rev-parse --git-dir)/claude-pre-pr-check"
mkdir -p "$state_dir"

# 3. ビルドとテスト（HEAD ごとに一度だけ）
if [ ! -f "$state_dir/tested-$head" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  log="$state_dir/build-$head.log"
  ./gradlew testDebugUnitTest assembleDebug --console=plain >"$log" 2>&1
  status=$?
  if [ $status -ne 0 ] || ! grep -q 'BUILD SUCCESSFUL' "$log"; then
    block "ビルドまたはユニットテストが失敗しました（終了コード $status）。直してからもう一度 PR を作ってください。" \
      "全ログ: $log" "--- 末尾 40 行 ---" "$(tail -n 40 "$log")"
  fi
  touch "$state_dir/tested-$head"
fi

# 4. PR に入る内容を見せて一度止める（同じ HEAD での 2 回目は通す）
if [ ! -f "$state_dir/reviewed-$head" ]; then
  touch "$state_dir/reviewed-$head"
  block "ビルドとテストは通りました。PR に入る内容を確認してください。" \
    "" "■ コミット（origin/main..HEAD）" "$commits" \
    "" "■ 変更ファイル" "$(git diff --stat origin/main...HEAD)" \
    "" "依頼と関係ないコミットやファイルが混ざっていなければ、同じコマンドをもう一度実行してください。混ざっていたら、ブランチを直してから実行してください。"
fi

exit 0
