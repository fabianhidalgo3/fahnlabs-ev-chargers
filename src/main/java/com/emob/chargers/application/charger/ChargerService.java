package com.emob.chargers.application.charger;

import com.emob.chargers.domain.exception.ConflictException;
import com.emob.chargers.domain.exception.ResourceNotFoundException;
import com.emob.chargers.domain.model.Charger;
import com.emob.chargers.domain.repository.ChargerRepository;
import com.emob.chargers.domain.shared.PageQuery;
import com.emob.chargers.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

/** Charger management use cases. */
@Service
@Transactional
public class ChargerService {

    private final ChargerRepository chargers;
    private final Clock clock;

    public ChargerService(ChargerRepository chargers, Clock clock) {
        this.chargers = chargers;
        this.clock = clock;
    }

    public Charger register(CreateChargerCommand cmd) {
        String code = cmd.code().trim();
        if (chargers.existsByCode(code)) {
            throw new ConflictException("A charger with code '%s' already exists".formatted(code));
        }
        Charger charger = Charger.register(code, cmd.name().trim(), cmd.location().trim(), cmd.powerKw(),
                cmd.connectorType(), cmd.status(), clock.instant());
        return chargers.save(charger);
    }

    @Transactional(readOnly = true)
    public PageResult<Charger> list(PageQuery pageQuery) {
        return chargers.findAllActive(pageQuery);
    }

    @Transactional(readOnly = true)
    public Charger get(UUID id) {
        return findActive(id);
    }

    public Charger update(UUID id, UpdateChargerCommand cmd) {
        Charger charger = findActive(id);
        charger.update(cmd.name().trim(), cmd.location().trim(), cmd.powerKw(), cmd.connectorType(),
                cmd.status(), clock.instant());
        return chargers.save(charger);
    }

    public void decommission(UUID id) {
        Charger charger = findActive(id);
        charger.decommission(clock.instant());
        chargers.save(charger);
    }

    private Charger findActive(UUID id) {
        return chargers.findActiveById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Charger", id));
    }
}
