package com.railway.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Document(collection = "trains")
public class Train {

    @Id
    private String id;

    @Indexed(unique = true)
    private String trainNumber;

    private String trainName;
    private String source;
    private String destination;
    private String departureTime;
    private String arrivalTime;
    private String duration;

    private Map<String, Double> fareByClass = new HashMap<>();
    private Map<String, Integer> seatsByClass = new HashMap<>();
    private List<String> quotas = new ArrayList<>();

    public Train() {}

    public Train(String trainNumber, String trainName, String source, String destination,
                 String departureTime, String arrivalTime, String duration,
                 Map<String, Double> fareByClass, Map<String, Integer> seatsByClass, List<String> quotas) {
        this.trainNumber = trainNumber;
        this.trainName = trainName;
        this.source = source;
        this.destination = destination;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.duration = duration;
        this.fareByClass = fareByClass;
        this.seatsByClass = seatsByClass;
        this.quotas = quotas;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getTrainNumber() { return trainNumber; }
    public void setTrainNumber(String trainNumber) { this.trainNumber = trainNumber; }

    public String getTrainName() { return trainName; }
    public void setTrainName(String trainName) { this.trainName = trainName; }

    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public String getDepartureTime() { return departureTime; }
    public void setDepartureTime(String departureTime) { this.departureTime = departureTime; }

    public String getArrivalTime() { return arrivalTime; }
    public void setArrivalTime(String arrivalTime) { this.arrivalTime = arrivalTime; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Map<String, Double> getFareByClass() { return fareByClass; }
    public void setFareByClass(Map<String, Double> fareByClass) { this.fareByClass = fareByClass; }

    public Map<String, Integer> getSeatsByClass() { return seatsByClass; }
    public void setSeatsByClass(Map<String, Integer> seatsByClass) { this.seatsByClass = seatsByClass; }

    public List<String> getQuotas() { return quotas; }
    public void setQuotas(List<String> quotas) { this.quotas = quotas; }
}
