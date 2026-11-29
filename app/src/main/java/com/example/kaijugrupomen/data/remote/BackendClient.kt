package com.example.kaijugrupomen.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object BackendClient {
    private const val URL_BASE = "http://18.206.221.65:8081/"

    var token: String? = null

    val api: BackendApi by lazy {
        val clienteHttp = OkHttpClient.Builder()
            .callTimeout(20, TimeUnit.SECONDS)
            .addInterceptor { cadena ->
                val peticion = cadena.request().newBuilder()
                token?.let { peticion.header("Authorization", "Bearer $it") }
                cadena.proceed(peticion.build())
            }
            .build()

        Retrofit.Builder()
            .baseUrl(URL_BASE)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BackendApi::class.java)
    }
}
