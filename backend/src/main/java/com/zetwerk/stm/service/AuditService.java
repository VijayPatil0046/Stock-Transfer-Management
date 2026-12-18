package com.zetwerk.stm.service;

import com.zetwerk.stm.domain.AppUser;
import com.zetwerk.stm.domain.AuditEvent;
import com.zetwerk.stm.dto.AuthDtos.AuditEventResponse;
import com.zetwerk.stm.repository.AppUserRepository;
import com.zetwerk.stm.repository.AuditEventRepository;
import com.zetwerk.stm.security.AuthenticatedUser;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditEventRepository auditRepository;
    private final AppUserRepository userRepository;

    public AuditService(AuditEventRepository auditRepository, AppUserRepository userRepository) {
        this.auditRepository = auditRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void record(AuthenticatedUser actor, String action, String entityType, UUID entityId, String details) {
        AuditEvent event = new AuditEvent();
        event.setActor(actor == null ? null : userRepository.getReferenceById(actor.id()));
        event.setAction(action);
        event.setEntityType(entityType);
        event.setEntityId(entityId);
        event.setDetails(details);
        auditRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Page<AuditEventResponse> list(Pageable pageable) {
        return auditRepository.findAllByOrderByCreatedAtDesc(pageable).map(event -> {
            AppUser actor = event.getActor();
            return new AuditEventResponse(
                    event.getId(),
                    actor == null ? null : actor.getId(),
                    actor == null ? null : actor.getName(),
                    actor == null ? null : actor.getEmail(),
                    event.getAction(),
                    event.getEntityType(),
                    event.getEntityId(),
                    event.getDetails(),
                    event.getCreatedAt());
        });
    }
}
