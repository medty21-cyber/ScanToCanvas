package com.scantocanvas.app.domain

open class UserFacingException(message: String) : Exception(message)

class UserInputException(message: String) : UserFacingException(message)

class AuthException(message: String) : UserFacingException(message)

class NetworkException(message: String) : UserFacingException(message)

class OperationException(message: String) : UserFacingException(message)
