package com.karate.api.service

import com.karate.api.config.JwtConfig
import com.karate.api.dto.AuthRequest
import com.karate.api.dto.AuthResponse
import com.karate.api.dto.PlayerResponse
import com.karate.api.dto.PlayerStatsResponse
import com.karate.api.dto.RegisterRequest
import com.karate.api.model.Player
import com.karate.api.repository.PlayerRepository
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import java.util.UUID

@Service
class PlayerService(
    private val playerRepository: PlayerRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtConfig: JwtConfig
) {

    fun register(request: RegisterRequest): AuthResponse {
        if (playerRepository.findByUsername(request.username) != null) {
            throw IllegalArgumentException("Username already exists")
        }
        if (playerRepository.findByEmail(request.email) != null) {
            throw IllegalArgumentException("Email already exists")
        }

        val player = Player(
            id = UUID.randomUUID().toString(),
            username = request.username,
            email = request.email,
            password = passwordEncoder.encode(request.password)
        )
        
        val savedPlayer = playerRepository.save(player)
        val token = jwtConfig.generateToken(savedPlayer.username)
        
        return AuthResponse(
            token = token,
            username = savedPlayer.username,
            email = savedPlayer.email,
            beltLevel = savedPlayer.currentBelt
        )
    }

    fun login(request: AuthRequest): AuthResponse {
        val player = playerRepository.findByUsername(request.username)
            ?: throw IllegalArgumentException("Player not found")

        if (!passwordEncoder.matches(request.password, player.password)) {
            throw IllegalArgumentException("Invalid password")
        }

        val token = jwtConfig.generateToken(player.username)
        
        return AuthResponse(
            token = token,
            username = player.username,
            email = player.email,
            beltLevel = player.currentBelt
        )
    }

    fun getPlayerById(id: String): PlayerResponse? {
        return playerRepository.findById(id).orElse(null)?.toResponse()
    }

    fun getPlayerByUsername(username: String): PlayerResponse? {
        return playerRepository.findByUsername(username)?.toResponse()
    }

    fun getAllPlayers(): List<PlayerResponse> {
        return playerRepository.findByIsActiveTrue().map { it.toResponse() }
    }

    private fun Player.toResponse(): PlayerResponse {
        return PlayerResponse(
            id = id ?: "",
            username = username,
            email = email,
            resistance = resistance,
            currentBelt = currentBelt,
            completedKatas = completedKatas,
            stats = PlayerStatsResponse(
                gamesPlayed = stats.gamesPlayed,
                gamesWon = stats.gamesWon,
                ipponsScored = stats.ipponsScored,
                perfectKatas = stats.perfectKatas
            )
        )
    }
}
