package com.railway.controller;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import com.railway.service.TrainService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trains")
public class TrainController {

    private final TrainService trainService;

    public TrainController(TrainService trainService) {
        this.trainService = trainService;
    }

    @GetMapping
    public List<Train> getAll() {
        return trainService.getAllTrains();
    }

    @PostMapping("/search")
    public List<Train> search(@Valid @RequestBody TrainSearchRequest request) {
        return trainService.searchTrains(request);
    }
}
