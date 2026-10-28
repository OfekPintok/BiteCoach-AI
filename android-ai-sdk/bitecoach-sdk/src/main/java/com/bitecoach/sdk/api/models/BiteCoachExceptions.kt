package com.bitecoach.sdk.api.models

public sealed class BiteCoachException(message: String, cause: Throwable? = null) : Exception(message, cause) {

    public class NetworkException(public val httpCode: Int, message: String) : BiteCoachException(message)

    public class ParsingException(cause: Throwable) : BiteCoachException("Failed to parse LLM response", cause)

    public class HallucinationException(message: String) : BiteCoachException(message)

    public class MealParsingStreamException(message: String, cause: Throwable? = null) : BiteCoachException(message, cause)
}