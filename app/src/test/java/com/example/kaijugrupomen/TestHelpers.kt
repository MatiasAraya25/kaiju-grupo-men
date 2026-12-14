package com.example.kaijugrupomen

import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

fun errorHttp(codigo: Int): HttpException =
    HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))
