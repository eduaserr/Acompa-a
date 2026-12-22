package es.acompanha.domain.usecase

import es.acompanha.domain.model.FamilyLink
import es.acompanha.domain.model.FamilyLinkStatus
import es.acompanha.domain.repository.FamilyLinkRepository
import java.security.SecureRandom
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class ObserveFamilyLinkUseCase(private val repository: FamilyLinkRepository) {
    operator fun invoke(ownerUserId: String): Flow<FamilyLink?> = repository.observeLinkForUser(ownerUserId)
}

class CreateFamilyLinkUseCase(private val repository: FamilyLinkRepository) {
    suspend operator fun invoke(elderUserId: String, familyUserId: String): FamilyLink {
        val code = (100000 + SecureRandom().nextInt(900000)).toString()
        val link = FamilyLink(
            id = UUID.randomUUID().toString(),
            elderUserId = elderUserId,
            familyUserId = familyUserId,
            inviteCode = code,
            status = FamilyLinkStatus.PENDING,
            createdAtEpochMillis = System.currentTimeMillis(),
        )
        repository.upsert(link)
        return link
    }
}

class AcceptFamilyLinkUseCase(private val repository: FamilyLinkRepository) {
    suspend operator fun invoke(code: String, familyUserId: String): FamilyLink? {
        val link = repository.getByInviteCode(code.trim()) ?: return null
        if (link.status != FamilyLinkStatus.PENDING) return null
        val accepted = link.copy(familyUserId = familyUserId, status = FamilyLinkStatus.ACCEPTED)
        repository.upsert(accepted)
        return accepted
    }
}

class RevokeFamilyLinkUseCase(private val repository: FamilyLinkRepository) {
    suspend operator fun invoke(linkId: String) = repository.revoke(linkId)
}
