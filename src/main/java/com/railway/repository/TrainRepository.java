package com.railway.repository;

import com.railway.model.Train;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface TrainRepository extends MongoRepository<Train, String> {
    Optional<Train> findByTrainNumber(String trainNumber);
    List<Train> findBySourceIgnoreCaseAndDestinationIgnoreCase(String source, String destination);
}
