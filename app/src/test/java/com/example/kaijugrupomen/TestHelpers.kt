package com.example.kaijugrupomen

import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

/** Crea una HttpException con el código indicado, para simular errores del servidor. */
fun errorHttp(codigo: Int): HttpException =
    HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))
