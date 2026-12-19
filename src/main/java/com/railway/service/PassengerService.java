package com.railway.service;

import com.railway.exception.BusinessException;
import com.railway.exception.ResourceNotFoundException;
import com.railway.model.Passenger;
import com.railway.repository.PassengerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class PassengerService {

    private static final Logger log = LoggerFactory.getLogger(PassengerService.class);

    private final PassengerRepository passengerRepository;

    public PassengerService(PassengerRepository passengerRepository) {
        this.passengerRepository = passengerRepository;
    }

    public List<Passenger> getAllPassengers(String search) {
        if (StringUtils.hasText(search)) {
            return passengerRepository.findByFullNameContainingIgnoreCase(search.trim());
        }
        return passengerRepository.findAll();
    }

    public Passenger getPassengerById(String id) {
        return passengerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found with id: " + id));
    }

    public Passenger createPassenger(Passenger passenger) {
        String normalizedName = passenger.getFullName().trim();
        Optional<Passenger> existing = passengerRepository
                .findFirstByFullNameIgnoreCaseAndAge(normalizedName, passenger.getAge());
        if (existing.isPresent()) {
            throw new BusinessException("A passenger profile with the same name and age already exists.");
        }
        passenger.setId(null);
        passenger.setFullName(normalizedName);
        if (passenger.getCreatedDate() == null) {
            passenger.setCreatedDate(Instant.now());
        }
        Passenger saved = passengerRepository.save(passenger);
        log.info("Created passenger profile id={} relationship={}", saved.getId(), saved.getRelationship());
        return saved;
    }

    public Passenger saveOrReuseProfile(Passenger passenger) {
        String normalizedName = passenger.getFullName().trim();
        Optional<Passenger> existing = passengerRepository
                .findFirstByFullNameIgnoreCaseAndAge(normalizedName, passenger.getAge());
        if (existing.isPresent()) {
            return existing.get();
        }
        passenger.setId(null);
        passenger.setFullName(normalizedName);
        passenger.setCreatedDate(Instant.now());
        Passenger saved = passengerRepository.save(passenger);
        log.info("Saved new passenger profile id={} relationship={}", saved.getId(), saved.getRelationship());
        return saved;
    }

    public Passenger updatePassenger(String id, Passenger updated) {
        Passenger existing = getPassengerById(id);
        existing.setFullName(updated.getFullName().trim());
        existing.setAge(updated.getAge());
        existing.setGender(updated.getGender());
        existing.setBerthPreference(updated.getBerthPreference());
        existing.setContactInfo(updated.getContactInfo());
        existing.setRelationship(updated.getRelationship());
        Passenger saved = passengerRepository.save(existing);
        log.info("Updated passenger profile id={}", saved.getId());
        return saved;
    }

    public void deletePassenger(String id) {
        Passenger existing = getPassengerById(id);
        passengerRepository.delete(existing);
        log.info("Deleted passenger profile id={}", id);
    }
}
