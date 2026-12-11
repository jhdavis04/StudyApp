package com.example.studyapp.data

import com.example.studyapp.security.PasswordHasher
import java.util.concurrent.ConcurrentHashMap

interface UserRepository {
    fun createAccount(account: User): Boolean
    fun logIn(email: String, password: String): User?
}

class UserRepositoryImpl : UserRepository{
    // Concurrent map because hashing/verifying runs on a background thread
    private val users = ConcurrentHashMap<String, User>()

    override fun createAccount(account: User): Boolean{
        // putIfAbsent returns null only if the email wasn't taken (atomic check-and-insert)
        return users.putIfAbsent(account.email, account) == null
    }

    // Slow on purpose (password hashing): call from a background thread
    override fun logIn(email: String, password: String): User? {
        val user = users[email] ?: return null
        return if (PasswordHasher.verify(password, user.passwordHash)) user else null
    }
}