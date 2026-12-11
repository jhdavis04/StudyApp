package com.example.studyapp.data

data class User(
    val name: String,
    val email: String,
    val passwordHash: String,   // output of PasswordHasher.hash(), never the plain password
    var loggedIn: Boolean = false
)
