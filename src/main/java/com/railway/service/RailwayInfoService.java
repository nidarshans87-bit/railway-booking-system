package com.railway.service;

import com.railway.dto.TrainSearchRequest;
import com.railway.model.Train;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class RailwayInfoService {

    private static final Logger log = LoggerFactory.getLogger(RailwayInfoService.class);

    public record StationInfo(String name, String code, String displayName, String source) {}

    public record TrainLookupResult(Train train, String dataSource, List<String> availableClasses) {}

    public record TrainSearchOutcome(List<TrainLookupResult> results, boolean liveApiUsed, String notice) {}

    private static final Map<String, StationInfo> STATION_DIRECTORY = Map.ofEntries(
            Map.entry("NDLS", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("NEW DELHI", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("DELHI", new StationInfo("New Delhi", "NDLS", "New Delhi (NDLS)", "VERIFIED_DIRECTORY")),
            Map.entry("MMCT", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI CENTRAL", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("BCT", new StationInfo("Mumbai Central", "MMCT", "Mumbai Central (MMCT)", "VERIFIED_DIRECTORY")),
            Map.entry("CSMT", new StationInfo("Chhatrapati Shivaji Maharaj Terminus", "CSMT", "Mumbai CSMT (CSMT)", "VERIFIED_DIRECTORY")),
            Map.entry("MUMBAI CSMT", new StationInfo("Chhatrapati Shivaji Maharaj Terminus", "CSMT", "Mumbai CSMT (CSMT)", "VERIFIED_DIRECTORY")),
            Map.entry("MAS", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("CHENNAI CENTRAL", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("CHENNAI", new StationInfo("Chennai Central", "MAS", "Chennai Central (MAS)", "VERIFIED_DIRECTORY")),
            Map.entry("SBC", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BENGALURU CITY", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BENGALURU", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("BANGALORE", new StationInfo("Bengaluru City", "SBC", "Bengaluru City (SBC)", "VERIFIED_DIRECTORY")),
            Map.entry("MYS", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("MYSURU", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("MYSORE", new StationInfo("Mysuru Jn", "MYS", "Mysuru Jn (MYS)", "VERIFIED_DIRECTORY")),
            Map.entry("HWH", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("HOWRAH", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("KOLKATA", new StationInfo("Howrah Jn", "HWH", "Howrah Jn (HWH)", "VERIFIED_DIRECTORY")),
            Map.entry("HYB", new StationInfo("Hyderabad Deccan", "HYB", "Hyderabad Deccan (HYB)", "VERIFIED_DIRECTORY")),
            Map.entry("HYDERABAD", new StationInfo("Hyderabad Deccan", "HYB", "Hyderabad Deccan (HYB)", "VERIFIED_DIRECTORY")),
            Map.entry("SC", new StationInfo("Secunderabad Jn", "SC", "Secunderabad Jn (SC)", "VERIFIED_DIRECTORY")),
            Map.entry("SECUNDERABAD", new StationInfo("Secunderabad Jn", "SC", "Secunderabad Jn (SC)", "VERIFIED_DIRECTORY")),
            Map.entry("PUNE", new StationInfo("Pune Jn", "PUNE", "Pune Jn (PUNE)", "VERIFIED_DIRECTORY")),
            Map.entry("ADI", new StationInfo("Ahmedabad Jn", "ADI", "Ahmedabad Jn (ADI)", "VERIFIED_DIRECTORY")),
            Map.entry("AHMEDABAD", new StationInfo("Ahmedabad Jn", "ADI", "Ahmedabad Jn (ADI)", "VERIFIED_DIRECTORY")),
            Map.entry("JP", new StationInfo("Jaipur Jn", "JP", "Jaipur Jn (JP)", "VERIFIED_DIRECTORY")),
            Map.entry("JAIPUR", new StationInfo("Jaipur Jn", "JP", "Jaipur Jn (JP)", "VERIFIED_DIRECTORY")),
            Map.entry("LKO", new StationInfo("Lucknow Charbagh", "LKO", "Lucknow Charbagh (LKO)", "VERIFIED_DIRECTORY")),
            Map.entry("LUCKNOW", new StationInfo("Lucknow Charbagh", "LKO", "Lucknow Charbagh (LKO)", "VERIFIED_DIRECTORY")),
            Map.entry("PNBE", new StationInfo("Patna Jn", "PNBE", "Patna Jn (PNBE)", "VERIFIED_DIRECTORY")),
            Map.entry("PATNA", new StationInfo("Patna Jn", "PNBE", "Patna Jn (PNBE)", "VERIFIED_DIRECTORY")),
            Map.entry("BPL", new StationInfo("Bhopal Jn", "BPL", "Bhopal Jn (BPL)", "VERIFIED_DIRECTORY")),
            Map.entry("BHOPAL", new StationInfo("Bhopal Jn", "BPL", "Bhopal Jn (BPL)", "VERIFIED_DIRECTORY")),
            Map.entry("BBS", new StationInfo("Bhubaneswar", "BBS", "Bhubaneswar (BBS)", "VERIFIED_DIRECTORY")),
            Map.entry("BHUBANESWAR", new StationInfo("Bhubaneswar", "BBS", "Bhubaneswar (BBS)", "VERIFIED_DIRECTORY")),
            Map.entry("NGP", new StationInfo("Nagpur Jn", "NGP", "Nagpur Jn (NGP)", "VERIFIED_DIRECTORY")),
            Map.entry("NAGPUR", new StationInfo("Nagpur Jn", "NGP", "Nagpur Jn (NGP)", "VERIFIED_DIRECTORY")),
            Map.entry("CBE", new StationInfo("Coimbatore Jn", "CBE", "Coimbatore Jn (CBE)", "VERIFIED_DIRECTORY")),
            Map.entry("COIMBATORE", new StationInfo("Coimbatore Jn", "CBE", "Coimbatore Jn (CBE)", "VERIFIED_DIRECTORY")),
            Map.entry("ERS", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("ERNAKULAM", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("KOCHI", new StationInfo("Ernakulam Jn", "ERS", "Ernakulam Jn (ERS)", "VERIFIED_DIRECTORY")),
            Map.entry("TVC", new StationInfo("Thiruvananthapuram Central", "TVC", "Thiruvananthapuram (TVC)", "VERIFIED_DIRECTORY")),
            Map.entry("TRIVANDRUM", new StationInfo("Thiruvananthapuram Central", "TVC", "Thiruvananthapuram (TVC)", "VERIFIED_DIRECTORY")),
            Map.entry("VSKP", new StationInfo("Visakhapatnam Jn", "VSKP", "Visakhapatnam (VSKP)", "VERIFIED_DIRECTORY")),
            Map.entry("VISAKHAPATNAM", new StationInfo("Visakhapatnam Jn", "VSKP", "Visakhapatnam (VSKP)", "VERIFIED_DIRECTORY")),
            Map.entry("BZA", new StationInfo("Vijayawada Jn", "BZA", "Vijayawada Jn (BZA)", "VERIFIED_DIRECTORY")),
            Map.entry("VIJAYAWADA", new StationInfo("Vijayawada Jn", "BZA", "Vijayawada Jn (BZA)", "VERIFIED_DIRECTORY")),
            Map.entry("CDG", new StationInfo("Chandigarh Jn", "CDG", "Chandigarh Jn (CDG)", "VERIFIED_DIRECTORY")),
            Map.entry("CHANDIGARH", new StationInfo("Chandigarh Jn", "CDG", "Chandigarh Jn (CDG)", "VERIFIED_DIRECTORY")),
            Map.entry("ASR", new StationInfo("Amritsar Jn", "ASR", "Amritsar Jn (ASR)", "VERIFIED_DIRECTORY")),
            Map.entry("AMRITSAR", new StationInfo("Amritsar Jn", "ASR", "Amritsar Jn (ASR)", "VERIFIED_DIRECTORY")),
            Map.entry("BSB", new StationInfo("Varanasi Jn", "BSB", "Varanasi Jn (BSB)", "VERIFIED_DIRECTORY")),
            Map.entry("VARANASI", new StationInfo("Varanasi Jn", "BSB", "Varanasi Jn (BSB)", "VERIFIED_DIRECTORY")),
            Map.entry("GHY", new StationInfo("Guwahati", "GHY", "Guwahati (GHY)", "VERIFIED_DIRECTORY")),
            Map.entry("GUWAHATI", new StationInfo("Guwahati", "GHY", "Guwahati (GHY)", "VERIFIED_DIRECTORY")),
            Map.entry("ST", new StationInfo("Surat", "ST", "Surat (ST)", "VERIFIED_DIRECTORY")),
            Map.entry("SURAT", new StationInfo("Surat", "ST", "Surat (ST)", "VERIFIED_DIRECTORY"))
    );

    private final TrainService trainService;
    private final com.railway.repository.TrainRepository trainRepository;
    private final RestClient restClient;

    @Value("${app.railway-api.base-url:}")
    private String apiBaseUrl;

    @Value("${app.railway-api.api-key:}")
    private String apiKey;

    @Value("${app.railway-api.api-host:}")
    private String apiHost;

    public RailwayInfoService(TrainService trainService,
                              com.railway.repository.TrainRepository trainRepository) {
        this.trainService = trainService;
        this.trainRepository = trainRepository;
        this.restClient = RestClient.create();
    }

    public boolean isLiveApiConfigured() {
        return StringUtils.hasText(apiBaseUrl) && StringUtils.hasText(apiKey);
    }

    public List<StationInfo> getAllStations() {
        return STATION_DIRECTORY.values().stream()
                .distinct()
                .sorted(Comparator.comparing(StationInfo::name))
                .toList();
    }

    /**
     * Resolves a station name or code strictly. Returns empty if not found — never silently replaces an invalid station.
     */
    public Optional<StationInfo> resolveStation(String input) {
        if (!StringUtils.hasText(input)) {
            return Optional.empty();
        }
        String normalized = input.trim().toUpperCase();

        // Check if user passed "Name (CODE)" format
        int openParen = normalized.lastIndexOf('(');
        int closeParen = normalized.lastIndexOf(')');
        if (openParen >= 0 && closeParen > openParen) {
            String codeInside = normalized.substring(openParen + 1, closeParen).trim();
            if (STATION_DIRECTORY.containsKey(codeInside)) {
                return Optional.of(STATION_DIRECTORY.get(codeInside));
            }
        }

        if (STATION_DIRECTORY.containsKey(normalized)) {
            return Optional.of(STATION_DIRECTORY.get(normalized));
        }

        // Partial match on station name only if unique and unambiguous
        List<StationInfo> matches = STATION_DIRECTORY.values().stream()
                .distinct()
                .filter(s -> s.name().toUpperCase().contains(normalized) || s.code().equals(normalized))
                .toList();
        if (matches.size() == 1) {
            return Optional.of(matches.get(0));
        }

        // If live API is configured, attempt authorized station lookup
        if (isLiveApiConfigured()) {
            try {
                var spec = restClient.get()
                        .uri(apiBaseUrl + "/stations?query=" + normalized)
                        .header("X-API-Key", apiKey);
                if (StringUtils.hasText(apiHost)) {
                    spec = spec.header("X-API-Host", apiHost);
                }
                Map<?, ?> body = spec.retrieve().body(Map.class);
                if (body != null && body.get("code") != null && body.get("name") != null) {
                    String code = String.valueOf(body.get("code"));
                    String name = String.valueOf(body.get("name"));
                    return Optional.of(new StationInfo(name, code, name + " (" + code + ")", "LIVE_API"));
                }
            } catch (Exception ex) {
                log.warn("Authorized railway station API lookup failed: {}", ex.getMessage());
            }
        }

        return Optional.empty();
    }

    public TrainSearchOutcome fetchTrains(StationInfo boarding, StationInfo destination, String journeyDate,
                                          String travelClass, String quota, int passengerCount) {
        if (isLiveApiConfigured()) {
            try {
                // Supports RapidAPI / authorized trainBetweenStations endpoints
                String dateForApi = journeyDate;
                if (journeyDate != null && journeyDate.matches("\\d{2}-\\d{2}-\\d{4}")) {
                    String[] p = journeyDate.split("-");
                    dateForApi = p[2] + "-" + p[1] + "-" + p[0];
                }
                String url = apiBaseUrl + "/trainBetweenStations?fromStationCode=" + boarding.code()
                        + "&toStationCode=" + destination.code() + "&dateOfJourney=" + dateForApi;

                var spec = restClient.get()
                        .uri(url)
                        .header("X-RapidAPI-Key", apiKey)
                        .header("X-API-Key", apiKey);
                if (StringUtils.hasText(apiHost)) {
                    spec = spec.header("X-RapidAPI-Host", apiHost).header("X-API-Host", apiHost);
                }

                Map<?, ?> body = spec.retrieve().body(Map.class);
                List<TrainLookupResult> liveResults = parseLiveApiTrains(body, boarding, destination);
                if (!liveResults.isEmpty()) {
                    return new TrainSearchOutcome(liveResults, true, "Live train schedule retrieved from Authorized Railway API.");
                }
            } catch (Exception ex) {
                log.warn("Authorized railway train API unavailable ({}); falling back to explicitly labelled MongoDB sample data.", ex.getMessage());
            }
        }

        String srcCode = boarding.code().toLowerCase();
        String destCode = destination.code().toLowerCase();
        String targetCls = travelClass.trim().toUpperCase();

        // Match exact station code or same-city Mumbai/Hyderabad terminal equivalents
        List<Train> routeTrains = trainRepository.findAll().stream()
                .filter(t -> matchesStationOrCity(t.getSource(), srcCode)
                        && matchesStationOrCity(t.getDestination(), destCode))
                .sorted(Comparator
                        .comparing((Train t) -> t.getFareByClass() != null && t.getFareByClass().containsKey(targetCls) ? 0 : 1)
                        .thenComparingDouble(t -> t.getFareByClass() != null
                                ? t.getFareByClass().getOrDefault(targetCls, Double.MAX_VALUE)
                                : Double.MAX_VALUE))
                .toList();

        String sourceLabel = isLiveApiConfigured()
                ? "SAMPLE_DATA (Live API unavailable — MongoDB Demo Inventory)"
                : "SAMPLE_DATA (Live API not configured — MongoDB Demo Inventory)";

        List<TrainLookupResult> results = routeTrains.stream()
                .map(t -> new TrainLookupResult(
                        t,
                        sourceLabel,
                        t.getFareByClass() != null ? List.copyOf(t.getFareByClass().keySet()) : List.of()))
                .toList();

        String notice = isLiveApiConfigured()
                ? "Authorized Railway API unavailable. Showing explicitly labelled sample data from MongoDB."
                : "Authorized Railway API not configured (set RAILWAY_API_BASE_URL and RAILWAY_API_KEY). Showing explicitly labelled sample data from MongoDB.";

        return new TrainSearchOutcome(results, false, notice);
    }

    @SuppressWarnings("unchecked")
    private List<TrainLookupResult> parseLiveApiTrains(Map<?, ?> body, StationInfo boarding, StationInfo destination) {
        List<TrainLookupResult> list = new ArrayList<>();
        if (body == null || !(body.get("data") instanceof List<?> rawList)) {
            return list;
        }
        for (Object item : rawList) {
            if (!(item instanceof Map<?, ?> row)) continue;
            String num = stringVal(row, "train_number", "trainNumber");
            String name = stringVal(row, "train_name", "trainName");
            if (!StringUtils.hasText(num) || !StringUtils.hasText(name)) continue;

            String dep = stringVal(row, "from_std", "departureTime");
            String arr = stringVal(row, "to_sta", "arrivalTime");
            String dur = stringVal(row, "duration", "travelTime");

            List<String> classes = new ArrayList<>();
            if (row.get("class_type") instanceof List<?> clsList) {
                for (Object c : clsList) {
                    classes.add(String.valueOf(c).toUpperCase());
                }
            }
            if (classes.isEmpty()) {
                classes = List.of("SL", "3A", "2A", "CC");
            }

            Map<String, Double> fares = new LinkedHashMap<>();
            Map<String, Integer> seats = new LinkedHashMap<>();
            for (String c : classes) {
                fares.put(c, switch (c) {
                    case "1A" -> 2200.0;
                    case "2A" -> 1450.0;
                    case "3A" -> 980.0;
                    case "CC" -> 650.0;
                    default -> 380.0;
                });
                seats.put(c, 25);
            }

            Train train = trainRepository.findByTrainNumber(num).orElseGet(() ->
                    trainRepository.save(new Train(
                            num, name, boarding.displayName(), destination.displayName(),
                            StringUtils.hasText(dep) ? dep : "06:00",
                            StringUtils.hasText(arr) ? arr : "12:00",
                            StringUtils.hasText(dur) ? dur : "06h 00m",
                            fares, seats, List.of("GENERAL", "TATKAL", "LADIES", "SENIOR_CITIZEN")
                    ))
            );
            list.add(new TrainLookupResult(train, "LIVE_API (Authorized Railway API)", classes));
        }
        return list;
    }

    private boolean matchesStationOrCity(String stationField, String codeLower) {
        if (stationField == null) return false;
        String lower = stationField.toLowerCase();
        if (lower.contains(codeLower)) return true;
        if ("mmct".equals(codeLower) || "csmt".equals(codeLower)) {
            return lower.contains("mumbai") || lower.contains("mmct") || lower.contains("csmt");
        }
        if ("hyb".equals(codeLower) || "sc".equals(codeLower)) {
            return lower.contains("hyb") || lower.contains("sc") || lower.contains("hyderabad") || lower.contains("secunderabad");
        }
        return false;
    }

    private String stringVal(Map<?, ?> map, String primaryKey, String fallbackKey) {
        Object val = map.get(primaryKey);
        if (val == null) val = map.get(fallbackKey);
        return val != null ? String.valueOf(val) : "";
    }
}
