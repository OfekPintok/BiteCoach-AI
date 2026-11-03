package com.ofekpintok.bitecoach.core.common

public sealed class AppException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause) {

    public class NetworkException(
        message: String,
        public val httpCode: Int? = null,
        cause: Throwable? = null
    ) : AppException(message, cause)

    public class UnauthorizedException(
        message: String = "Unauthorized"
    ) : AppException(message)

    public class ServerException(
        public val httpCode: Int,
        message: String
    ) : AppException(message)

    public class HallucinationException(
        message: String,
        cause: Throwable? = null
    ) : AppException(message, cause)

    public class ParsingException(
        message: String = "Failed to parse response",
        cause: Throwable? = null
    ) : AppException(message, cause)

    public class ValidationException(
        message: String
    ) : AppException(message)

    public class UnknownException(
        message: String,
        cause: Throwable? = null
    ) : AppException(message, cause)
}
