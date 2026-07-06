package com.geovannycode.customer.api

interface CustomerService {
    fun create(request: CustomerRequest): CustomerResponse
}
