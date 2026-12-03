package com.abekazuki.koelog.data.repository

/** 更新しようとした記録が、すでに無い */
class SessionNotFoundException(sessionId: Long) : Exception("記録が見つからない: $sessionId")
