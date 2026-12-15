package com.opsdeck.data.repository

import com.opsdeck.core.security.SecretCipher
import com.opsdeck.data.local.OpsDeckDao
import com.opsdeck.domain.model.ProviderFailure
import javax.inject.Inject
import javax.inject.Singleton

/** Reads and decrypts the stored credential for a connection on demand. */
@Singleton
class CredentialResolver @Inject constructor(
    private val dao: OpsDeckDao,
    private val cipher: SecretCipher,
) {
    suspend fun secret(connectionId: String): String {
        val entity = dao.getConnection(connectionId)
            ?: throw ProviderFailure.Remote("Connection not found. It may have been removed.")
        return try {
            cipher.decrypt(entity.encryptedSecret)
        } catch (e: Exception) {
            throw ProviderFailure.InvalidCredentials(
                "Stored credential cannot be read. Remove this connection and add it again.",
            )
        }
    }
}
