#!/bin/bash
# PR を作る前の確認を強制する PreToolUse フック（Bash）。
#
# PR を作るコマンド（gh pr create / new、gh api での作成）のときだけ動き、次の順で確認する。
#   1. main ブランチ上ではないこと、コミットしていない変更がないこと
#   2. origin/main..HEAD にコミットがあること
#   3. ビルドとユニットテストが通ること（同じ HEAD で一度通れば再実行しない）
#   4. PR に入るコミットと変更ファイルの一覧を見せ、一度止める
#      → エージェントが一覧を確認して同じコマンドをもう一度実行すれば通す
#
# 止めるときは終了コード 2 で終わり、stderr の内容がエージェントに渡る。
# 確認そのものができないとき（jq が無い、フォルダが分からないなど）は、通さずに止める。
# フックの時間切れや異常終了は、settings.json の "onFailure": "block" で止める。
#
# コマンドの文字列を見て判定するので、変数に分けて組み立てたコマンドなどは検出できない。
# うっかり確認を飛ばすのを防ぐためのもので、意図的な回避を防ぐものではない。

set -u

# settings.json の timeout（600 秒）より短くし、時間切れの理由を伝えられるようにする
BUILD_TIMEOUT=540

block() {
  printf '%s\n' "PR作成前チェックで止めました（.claude/hooks/pre-pr-check.sh）" "$@" \
    "" "※ このコマンドは丸ごと実行されていません。&& や ; でつないだ git push やファイルの書き出し（heredoc など）も行われていないので、再実行の前に必要な部分を確認してください。" >&2
  exit 2
}

input=$(cat)

# 入力を読めないときは、PR を作るコマンドらしければ止める（ほかのコマンドまでは止めない）
if ! command=$(printf '%s' "$input" | jq -er '.tool_input.command' 2>/dev/null) ||
  ! cwd=$(printf '%s' "$input" | jq -er '.cwd' 2>/dev/null); then
  if printf '%s' "$input" | tr '\n' ' ' | grep -Eq 'gh.*(pr.*(create|new)|api.*(pulls|createPullRequest))'; then
    block "フックの入力を読めないため、PR の内容を確認できません。jq が使えるか確認してください。"
  fi
  exit 0
fi

# 1. PR を作るコマンドか
case "$command" in
  *gh*) ;;
  *) exit 0 ;;
esac

# 行継続をつなぎ、改行を ; とみなして 1 行にする。heredoc の本文は、シェルに渡すもの以外は除く
# code は、さらにコメントと空白入りの引用文字列（コミットメッセージや検索語など）を除いたもの
line=$(printf '%s' "$command" | perl -0pe '
  s/^([^\n]*)<<-?\s*(["\x27]?)(\w+)\2([^\n]*)\n(.*?)^\s*\3\b/
    my ($p,$e,$t,$b)=($1,$3,$4,$5);
    ("$p $t" =~ m{(^|[\s;&|(\/])(bash|sh|zsh|eval)\b} || (!$2 && $b =~ m{\$\(|`})) ? "$p<<$e$t\n$b" : "$p<<$e$t\n"/gemsx;
  s/\\\n/ /g') &&
  code=$(printf '%s' "$line" | perl -0pe '
    my $sh = m{(^|[\s;&|(/])(?:(?:bash|sh|zsh)\s+-\w*c|eval|xargs)\b};
    my $out = "";
    while (/\G(?:(?<![^\s;|&(])\#[^\n]*|\x27([^\x27]*)\x27|"((?:[^"\\]|\\.)*)"|(\\.|.))/gs) {
      my $q = defined $1 ? $1 : $2;
      if (defined $3) { $out .= $3 }
      elsif (defined $q) {
        my $run = $sh || (defined $2 && $q =~ m{\$\(|`});
        $out .= $run ? " $q " : $q =~ /\s/ ? "Q" : $q;
      }
    }
    $_ = $out; s/\n/ ; /g') &&
  line=$(printf '%s' "$line" | perl -0pe 's/\n/ ; /g') ||
  block "コマンドを解析できないため、PR の内容を確認できません。perl が使えるか確認してください。"

start='(^|[^[:alnum:]_.-])gh'                                       # /path/to/gh や `gh も含む
flag='([[:space:]]+-{1,2}[[:alnum:]-]+(=[^[:space:]]+|[[:space:]]+[^-[:space:]][^[:space:]]*)?)*' # -R owner/repo など
creates_pr=no
if printf '%s' "$code" | grep -Eq "${start}${flag}[[:space:]]+pr${flag}[[:space:]]+(create|new)([^[:alnum:]_-]|\$)"; then
  creates_pr=pr
else
  # gh api：1 コマンドずつに区切り、pulls への送信か createPullRequest を探す
  while IFS= read -r part; do
    if printf '%s' "$part" | grep -q 'createPullRequest'; then
      creates_pr=api
    elif printf '%s' "$part" | grep -Eq '/pulls(["'\''[:space:]]|$)' &&
      ! printf '%s' "$part" | grep -Eqi '(-X|--method)[[:space:]=]*["'\'']?GET'; then
      # gh api は -f などの値や --input があると既定で POST になる
      if printf '%s' "$part" | grep -Eqi '(-X|--method)[[:space:]=]*["'\'']?POST|[[:space:]](-f|-F|--field|--raw-field|--input)'; then
        creates_pr=api
      fi
    fi
  done < <(printf '%s\n' "$line" | grep -Eo "${start}${flag}[[:space:]]+api[[:space:]].*" | perl -pe 's/\s*(&&|\|\||;|\|)\s*/\n/g')
fi
[ "$creates_pr" != no ] || exit 0

# 2. どのフォルダの PR か
# CLAUDE_PROJECT_DIR はセッションの開始フォルダのままなので、worktree で作業していると別のブランチを
# 確認してしまう。今のフォルダ（cwd）と、同じコマンドの中の cd から決める
cd "$cwd" 2>/dev/null || block "作業フォルダ $cwd に移動できないため、PR の内容を確認できません。"

# PR を作る gh より前の部分だけを見る
before=$(printf '%s' "$line" | perl -pe 's/(?:^|[^\w.-])gh["\x27]?\s(?:[^;&|]*?\s)?(?:create|new|api)\b.*//')
if printf '%s' "$before" | grep -Eq '\([[:space:]]*(cd|pushd)[[:space:]]'; then
  block "( ) の中の cd は読み取れません。cd と PR の作成を別のコマンドに分けて実行してください。"
fi
while IFS= read -r dir; do
  [ -n "$dir" ] || continue
  case "$dir" in
    \"*\" | \'*\') dir=${dir:1:${#dir}-2} ;;
  esac
  case "$dir" in
    *'$'* | *'`'* | *'\'* | *'*'* | '~'* | -*)
      block "cd の移動先（$dir）を読み取れません。cd と PR の作成を別のコマンドに分けて実行してください。" ;;
  esac
  cd "$dir" 2>/dev/null || block "cd の移動先（$dir）がありません。"
done < <(printf '%s' "$before" | perl -ne 'while (/(?:^|[;&|(\s])(?:cd|pushd)\s+("[^"]*"|'"'"'[^'"'"']*'"'"'|[^\s;&|)]+)/g) { print "$1\n" }')

common_dir() { (cd "$1" 2>/dev/null && cd "$(git rev-parse --git-common-dir 2>/dev/null)" 2>/dev/null && pwd -P); }
here=$(git rev-parse --show-toplevel 2>/dev/null)
project=$(common_dir "${CLAUDE_PROJECT_DIR:-$cwd}")
[ -n "$project" ] || block "プロジェクトのリポジトリを特定できないため、PR の内容を確認できません。"
if [ -z "$here" ] || [ "$(common_dir "$here")" != "$project" ]; then
  # 別のリポジトリの PR は対象外。ただし外から指定して作る場合は、どのリポジトリか判断できないので止める
  if [ -z "$here" ] || printf '%s' "$line" | grep -Eq '[[:space:]](-R|--repo)|[[:space:]]api[[:space:]]'; then
    block "このリポジトリの外から PR を作ろうとしています。PR にするブランチのあるフォルダに移動して実行してください。"
  fi
  exit 0
fi
cd "$here" || block "フォルダ $here に移動できません。"

branch=$(git rev-parse --abbrev-ref HEAD)
if [ "$branch" = "main" ]; then
  block "main ブランチ上にいます（$here）。作業ブランチを最新の origin/main から切ってください。"
fi

# --head で別のブランチを指定すると、確認していない内容の PR になる
if [ "$creates_pr" = pr ]; then
  head_opt=$(printf '%s' "$code" | perl -ne 'print $1 if /\b(?:create|new)\b.*?\s(?:--head[=\s]\s*|-H[=\s]?\s*)([^\s;&|]+)/')
  if [ -n "$head_opt" ] && [ "${head_opt##*:}" != "$branch" ]; then
    block "--head に今のブランチ（$branch）と違う $head_opt が指定されています。そのブランチのあるフォルダで実行してください。"
  fi
fi

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  block "コミットしていない変更があります（$here）。PR に含めるならコミットし、不要なら取り消してください。" \
    "$(git status --short --untracked-files=no)"
fi

git fetch --quiet origin main 2>/dev/null ||
  block "origin/main を取得できないため、PR に入る内容を確認できません。ネットワークと認証を確認してください。"

commits=$(git log --oneline origin/main..HEAD)
if [ -z "$commits" ]; then
  block "origin/main..HEAD にコミットがありません（$here）。PR にする変更がコミットされているか確認してください。"
fi

head=$(git rev-parse HEAD)
state_dir="$(git rev-parse --absolute-git-dir)/claude-pre-pr-check"
mkdir -p "$state_dir" || block "確認の記録を書き込めません: $state_dir"

# 3. ビルドとテスト（HEAD ごとに一度だけ）
if [ ! -f "$state_dir/tested-$head" ]; then
  export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
  log="$state_dir/build-$head.log"
  # macOS に timeout コマンドが無いので、perl の alarm で打ち切る（終了コードは 128 + 14）
  perl -e 'alarm shift; exec @ARGV or exit 127' "$BUILD_TIMEOUT" \
    ./gradlew testDebugUnitTest assembleDebug --console=plain >"$log" 2>&1
  status=$?
  if [ $status -eq 142 ]; then
    block "ビルドが ${BUILD_TIMEOUT} 秒で終わりませんでした。先にビルドを済ませてから、もう一度 PR を作ってください。" "全ログ: $log"
  fi
  if [ $status -ne 0 ] || ! grep -q 'BUILD SUCCESSFUL' "$log"; then
    block "ビルドまたはユニットテストが失敗しました（終了コード $status）。直してからもう一度 PR を作ってください。" \
      "全ログ: $log" "--- 末尾 40 行 ---" "$(tail -n 40 "$log")"
  fi
  touch "$state_dir/tested-$head"
fi

# 4. PR に入る内容を見せて一度止める（同じ HEAD での 2 回目は通す）
if [ ! -f "$state_dir/reviewed-$head" ]; then
  touch "$state_dir/reviewed-$head"
  block "ビルドとテストは通りました。PR に入る内容を確認してください（$here のブランチ $branch）。" \
    "" "■ コミット（origin/main..HEAD）" "$commits" \
    "" "■ 変更ファイル" "$(git diff --stat origin/main...HEAD)" \
    "" "依頼と関係ないコミットやファイルが混ざっていなければ、同じコマンドをもう一度実行してください。混ざっていたら、ブランチを直してから実行してください。"
fi

exit 0
