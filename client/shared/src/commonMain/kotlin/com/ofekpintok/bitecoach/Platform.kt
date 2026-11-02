package com.ofekpintok.bitecoach

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform