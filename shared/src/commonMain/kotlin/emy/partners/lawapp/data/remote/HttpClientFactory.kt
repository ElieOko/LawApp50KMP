package emy.partners.lawapp.data.remote

import io.ktor.client.HttpClient

expect fun createHttpClient(): HttpClient

/** Client sans Content-Type JSON ni base API, pour télécharger un lien public. */
expect fun createFileHttpClient(): HttpClient
