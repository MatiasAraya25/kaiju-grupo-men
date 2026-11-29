package com.example.kaijugrupomen.data.remote

import com.example.kaijugrupomen.data.model.LoginRequest
import com.example.kaijugrupomen.data.model.LoginResponse
import com.example.kaijugrupomen.data.model.UsuarioDto
import com.example.kaijugrupomen.data.model.UsuarioRequest
import com.example.kaijugrupomen.data.model.UsuarioUpdateRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface BackendApi {
    @POST("api/auth/login")
    suspend fun login(@Body datos: LoginRequest): LoginResponse

    @GET("api/usuarios")
    suspend fun listarUsuarios(): List<UsuarioDto>

    @POST("api/usuarios")
    suspend fun crearUsuario(@Body datos: UsuarioRequest): UsuarioDto

    @PUT("api/usuarios/{id}")
    suspend fun actualizarUsuario(@Path("id") id: Long, @Body datos: UsuarioUpdateRequest): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminarUsuario(@Path("id") id: Long): Response<Unit>
}
