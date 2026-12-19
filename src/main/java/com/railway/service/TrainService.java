package com.railway.service;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import com.railway.repository.TrainRepository;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class TrainService {

    private final TrainRepository trainRepository;
    private final MongoTemplate mongoTemplate;

    public TrainService(TrainRepository trainRepository, MongoTemplate mongoTemplate) {
        this.trainRepository = trainRepository;
        this.mongoTemplate = mongoTemplate;
    }

    public List<Train> getAllTrains() {
        return trainRepository.findAll();
    }

    public List<Train> searchTrains(TrainSearchRequest req) {
        String src = req.getSource().trim().toLowerCase();
        String dest = req.getDestination().trim().toLowerCase();
        String travelClass = req.getTravelClass().trim().toUpperCase();
        String quota = req.getQuota().trim().toUpperCase();

        return trainRepository.findAll().stream()
                .filter(t -> t.getSource().toLowerCase().contains(src)
                        && t.getDestination().toLowerCase().contains(dest))
                .filter(t -> t.getFareByClass() != null && t.getFareByClass().containsKey(travelClass))
                .filter(t -> t.getQuotas() == null || t.getQuotas().isEmpty() || t.getQuotas().contains(quota))
                .sorted(Comparator.comparingDouble(t -> t.getFareByClass().getOrDefault(travelClass, Double.MAX_VALUE)))
                .toList();
    }

    public Optional<Train> findBestSuitableTrain(String source, String destination, String travelClass,
                                                 String quota, int passengerCount, String preferredTrainId) {
        TrainSearchRequest req = new TrainSearchRequest();
        req.setSource(source);
        req.setDestination(destination);
        req.setTravelClass(travelClass);
        req.setQuota(quota);
        req.setPassengerCount(passengerCount);

        List<Train> matching = searchTrains(req);

        if (StringUtils.hasText(preferredTrainId)) {
            Optional<Train> preferred = matching.stream()
                    .filter(t -> t.getId().equals(preferredTrainId) || t.getTrainNumber().equals(preferredTrainId))
                    .filter(t -> t.getSeatsByClass().getOrDefault(travelClass.toUpperCase(), 0) >= passengerCount)
                    .findFirst();
            if (preferred.isPresent()) {
                return preferred;
            }
        }

        // Automatically select the lowest-fare suitable train with enough seats
        return matching.stream()
                .filter(t -> t.getSeatsByClass().getOrDefault(travelClass.toUpperCase(), 0) >= passengerCount)
                .findFirst();
    }

    public boolean reserveSeatsAtomically(String trainId, String travelClass, int count) {
        String seatField = "seatsByClass." + travelClass.toUpperCase();
        Query query = new Query(Criteria.where("_id").is(trainId).and(seatField).gte(count));
        Update update = new Update().inc(seatField, -count);
        Train updated = mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Train.class);
        return updated != null;
    }

    public void restoreSeatsAtomically(String trainId, String travelClass, int count) {
        String seatField = "seatsByClass." + travelClass.toUpperCase();
        Query query = new Query(Criteria.where("_id").is(trainId));
        Update update = new Update().inc(seatField, count);
        mongoTemplate.findAndModify(query, update,
                FindAndModifyOptions.options().returnNew(true), Train.class);
    }

    public double calculateTotalFare(Train train, String travelClass, String quota, int passengerCount) {
        double baseFare = train.getFareByClass().getOrDefault(travelClass.toUpperCase(), 0.0);
        double multiplier = switch (quota.toUpperCase()) {
            case "TATKAL" -> 1.25;
            case "SENIOR_CITIZEN" -> 0.80;
            default -> 1.0;
        };
        return Math.round(baseFare * multiplier * passengerCount * 100.0) / 100.0;
    }
}
