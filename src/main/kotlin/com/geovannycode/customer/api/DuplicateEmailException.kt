package com.geovannycode.customer.api

class DuplicateEmailException(email: String) : RuntimeException("Email already registered: $email")
