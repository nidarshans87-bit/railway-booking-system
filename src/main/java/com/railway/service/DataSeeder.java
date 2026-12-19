package com.railway.service;

import com.railway.model.Passenger;
import com.railway.model.Train;
import com.railway.model.Wallet;
import com.railway.repository.PassengerRepository;
import com.railway.repository.TrainRepository;
import com.railway.repository.WalletRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final TrainRepository trainRepository;
    private final WalletRepository walletRepository;
    private final PassengerRepository passengerRepository;
    private final RailwayInfoService railwayInfoService;

    @Value("${app.demo.default-user-id:demo-user}")
    private String defaultUserId;

    @Value("${app.demo.initial-wallet-balance:5000.0}")
    private double initialBalance;

    public DataSeeder(TrainRepository trainRepository,
                      WalletRepository walletRepository,
                      PassengerRepository passengerRepository,
                      RailwayInfoService railwayInfoService) {
        this.trainRepository = trainRepository;
        this.walletRepository = walletRepository;
        this.passengerRepository = passengerRepository;
        this.railwayInfoService = railwayInfoService;
    }

    @Override
    public void run(String... args) {
        seedTrainsIfEmpty();
        seedDemoWalletIfMissing();
        seedPassengersIfEmpty();
    }

    private void seedTrainsIfEmpty() {
        List<String> allQuotas = List.of("GENERAL", "TATKAL", "LADIES", "SENIOR_CITIZEN");

        List<Train> sampleTrains = List.of(
                new Train("12952", "Mumbai Rajdhani Express", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "16:55", "08:35", "15h 40m",
                        Map.of("3A", 1450.0, "2A", 2150.0, "1A", 3650.0),
                        Map.of("3A", 42, "2A", 24, "1A", 10),
                        allQuotas),
                new Train("12951", "New Delhi Rajdhani Express", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "17:00", "08:32", "15h 32m",
                        Map.of("3A", 1450.0, "2A", 2150.0, "1A", 3650.0),
                        Map.of("3A", 40, "2A", 22, "1A", 8),
                        allQuotas),
                new Train("12954", "August Kranti Rajdhani", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "17:15", "10:05", "16h 50m",
                        Map.of("3A", 1320.0, "2A", 1980.0, "1A", 3450.0),
                        Map.of("3A", 36, "2A", 18, "1A", 8),
                        allQuotas),
                new Train("12138", "Punjab Mail Express", "New Delhi (NDLS)", "Mumbai Central (MMCT)",
                        "05:10", "07:35", "26h 25m",
                        Map.of("SL", 620.0, "3A", 1180.0, "2A", 1740.0),
                        Map.of("SL", 72, "3A", 30, "2A", 14),
                        allQuotas),
                new Train("12008", "Shatabdi Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "06:00", "10:55", "04h 55m",
                        Map.of("CC", 780.0, "1A", 1520.0),
                        Map.of("CC", 65, "1A", 12),
                        allQuotas),
                new Train("12007", "Mysuru Shatabdi Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "15:15", "20:05", "04h 50m",
                        Map.of("CC", 780.0, "1A", 1520.0),
                        Map.of("CC", 60, "1A", 10),
                        allQuotas),
                new Train("12657", "Bengaluru Mail", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "22:50", "04:35", "05h 45m",
                        Map.of("SL", 290.0, "3A", 690.0, "2A", 1050.0, "1A", 1750.0),
                        Map.of("SL", 95, "3A", 44, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12658", "Chennai Mail", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "22:40", "04:30", "05h 50m",
                        Map.of("SL", 290.0, "3A", 690.0, "2A", 1050.0, "1A", 1750.0),
                        Map.of("SL", 88, "3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12627", "Karnataka Express", "Bengaluru City (SBC)", "New Delhi (NDLS)",
                        "19:20", "09:00", "37h 40m",
                        Map.of("SL", 840.0, "3A", 1890.0, "2A", 2780.0, "1A", 4620.0),
                        Map.of("SL", 80, "3A", 38, "2A", 16, "1A", 6),
                        allQuotas),
                new Train("22691", "Bengaluru Rajdhani", "Bengaluru City (SBC)", "New Delhi (NDLS)",
                        "20:00", "05:30", "33h 30m",
                        Map.of("3A", 2150.0, "2A", 3120.0, "1A", 5100.0),
                        Map.of("3A", 28, "2A", 14, "1A", 5),
                        allQuotas),
                new Train("12302", "Howrah Rajdhani Express", "New Delhi (NDLS)", "Howrah Jn (HWH)",
                        "16:50", "09:55", "17h 05m",
                        Map.of("3A", 1580.0, "2A", 2320.0, "1A", 3980.0),
                        Map.of("3A", 40, "2A", 22, "1A", 8),
                        allQuotas),
                new Train("12760", "Charminar Express", "Chennai Central (MAS)", "Hyderabad Deccan (HYB)",
                        "18:10", "06:40", "12h 30m",
                        Map.of("SL", 420.0, "3A", 990.0, "2A", 1480.0),
                        Map.of("SL", 85, "3A", 48, "2A", 18),
                        allQuotas),
                new Train("12759", "Charminar Express", "Hyderabad Deccan (HYB)", "Chennai Central (MAS)",
                        "18:00", "06:35", "12h 35m",
                        Map.of("SL", 420.0, "3A", 990.0, "2A", 1480.0),
                        Map.of("SL", 82, "3A", 44, "2A", 16),
                        allQuotas),
                new Train("12301", "New Delhi Rajdhani Express", "Howrah Jn (HWH)", "New Delhi (NDLS)",
                        "16:50", "10:05", "17h 15m",
                        Map.of("3A", 1580.0, "2A", 2320.0, "1A", 3980.0),
                        Map.of("3A", 38, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12958", "Swarna Jayanti Rajdhani", "Ahmedabad Jn (ADI)", "New Delhi (NDLS)",
                        "17:45", "07:30", "13h 45m",
                        Map.of("3A", 1290.0, "2A", 1890.0, "1A", 3220.0),
                        Map.of("3A", 45, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12957", "Ahmedabad Rajdhani Express", "New Delhi (NDLS)", "Ahmedabad Jn (ADI)",
                        "19:55", "09:40", "13h 45m",
                        Map.of("3A", 1290.0, "2A", 1890.0, "1A", 3220.0),
                        Map.of("3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12015", "Ajmer Shatabdi Express", "New Delhi (NDLS)", "Jaipur Jn (JP)",
                        "06:05", "10:40", "04h 35m",
                        Map.of("CC", 710.0, "1A", 1420.0),
                        Map.of("CC", 60, "1A", 10),
                        allQuotas),
                new Train("12016", "New Delhi Shatabdi Express", "Jaipur Jn (JP)", "New Delhi (NDLS)",
                        "17:50", "22:30", "04h 40m",
                        Map.of("CC", 710.0, "1A", 1420.0),
                        Map.of("CC", 58, "1A", 10),
                        allQuotas),
                new Train("12124", "Deccan Queen Express", "Pune Jn (PUNE)", "Mumbai CSMT (CSMT)",
                        "07:15", "10:25", "03h 10m",
                        Map.of("CC", 360.0, "2A", 720.0),
                        Map.of("CC", 75, "2A", 22),
                        allQuotas),
                new Train("12123", "Deccan Queen Express", "Mumbai CSMT (CSMT)", "Pune Jn (PUNE)",
                        "17:10", "20:25", "03h 15m",
                        Map.of("CC", 360.0, "2A", 720.0),
                        Map.of("CC", 70, "2A", 20),
                        allQuotas),
                new Train("12296", "Sanghamitra Express", "Bengaluru City (SBC)", "Patna Jn (PNBE)",
                        "09:00", "06:20", "45h 20m",
                        Map.of("SL", 940.0, "3A", 2210.0, "2A", 3190.0),
                        Map.of("SL", 90, "3A", 36, "2A", 14),
                        allQuotas),
                new Train("12420", "Gomti Express", "New Delhi (NDLS)", "Lucknow Charbagh (LKO)",
                        "12:20", "21:30", "09h 10m",
                        Map.of("CC", 640.0, "2A", 1210.0),
                        Map.of("CC", 64, "2A", 18),
                        allQuotas),
                new Train("12002", "Bhopal Shatabdi Express", "New Delhi (NDLS)", "Bhopal Jn (BPL)",
                        "06:00", "14:25", "08h 25m",
                        Map.of("CC", 1120.0, "1A", 2250.0),
                        Map.of("CC", 55, "1A", 10),
                        allQuotas),
                new Train("12678", "Ernakulam Intercity Express", "Bengaluru City (SBC)", "Ernakulam Jn (ERS)",
                        "06:10", "16:55", "10h 45m",
                        Map.of("CC", 580.0, "SL", 340.0),
                        Map.of("CC", 68, "SL", 90),
                        allQuotas),
                new Train("12675", "Kovai Express", "Chennai Central (MAS)", "Coimbatore Jn (CBE)",
                        "06:10", "14:05", "07h 55m",
                        Map.of("CC", 520.0, "SL", 310.0),
                        Map.of("CC", 72, "SL", 85),
                        allQuotas),
                new Train("12840", "Howrah Mail", "Chennai Central (MAS)", "Howrah Jn (HWH)",
                        "19:15", "22:55", "27h 40m",
                        Map.of("SL", 680.0, "3A", 1640.0, "2A", 2380.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12014", "Amritsar Shatabdi Express", "New Delhi (NDLS)", "Amritsar Jn (ASR)",
                        "16:30", "22:35", "06h 05m",
                        Map.of("CC", 890.0, "1A", 1740.0),
                        Map.of("CC", 62, "1A", 10),
                        allQuotas),
                new Train("22436", "Vande Bharat Express", "New Delhi (NDLS)", "Varanasi Jn (BSB)",
                        "06:00", "14:00", "08h 00m",
                        Map.of("CC", 1750.0, "1A", 3310.0),
                        Map.of("CC", 70, "1A", 12),
                        allQuotas),
                new Train("12424", "Dibrugarh Rajdhani Express", "New Delhi (NDLS)", "Guwahati (GHY)",
                        "16:20", "17:50", "25h 30m",
                        Map.of("3A", 2180.0, "2A", 3140.0, "1A", 5280.0),
                        Map.of("3A", 36, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("22823", "Bhubaneswar Rajdhani", "Bhubaneswar (BBS)", "New Delhi (NDLS)",
                        "09:30", "09:55", "24h 25m",
                        Map.of("3A", 1980.0, "2A", 2890.0, "1A", 4820.0),
                        Map.of("3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12724", "Telangana Express", "New Delhi (NDLS)", "Hyderabad Deccan (HYB)",
                        "16:00", "17:10", "25h 10m",
                        Map.of("SL", 690.0, "3A", 1720.0, "2A", 2490.0, "1A", 4190.0),
                        Map.of("SL", 80, "3A", 38, "2A", 16, "1A", 6),
                        allQuotas),
                new Train("12723", "Telangana Express", "Hyderabad Deccan (HYB)", "New Delhi (NDLS)",
                        "06:25", "07:40", "25h 15m",
                        Map.of("SL", 690.0, "3A", 1720.0, "2A", 2490.0, "1A", 4190.0),
                        Map.of("SL", 78, "3A", 36, "2A", 14, "1A", 6),
                        allQuotas),
                new Train("12610", "Mysuru Express", "Chennai Central (MAS)", "Mysuru Jn (MYS)",
                        "13:35", "22:30", "08h 55m",
                        Map.of("CC", 590.0, "SL", 320.0),
                        Map.of("CC", 66, "SL", 92),
                        allQuotas),
                new Train("12864", "Yesvantpur Howrah Express", "Bengaluru City (SBC)", "Howrah Jn (HWH)",
                        "19:35", "06:25", "34h 50m",
                        Map.of("SL", 760.0, "3A", 1890.0, "2A", 2740.0),
                        Map.of("SL", 84, "3A", 42, "2A", 16),
                        allQuotas),
                new Train("12613", "Tippu Superfast Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "11:30", "14:00", "02h 30m",
                        Map.of("CC", 340.0, "SL", 165.0, "3A", 510.0, "2A", 760.0),
                        Map.of("CC", 72, "SL", 90, "3A", 36, "2A", 16),
                        allQuotas),
                new Train("12614", "Tippu Superfast Express", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "14:15", "16:45", "02h 30m",
                        Map.of("CC", 340.0, "SL", 165.0, "3A", 510.0, "2A", 760.0),
                        Map.of("CC", 70, "SL", 88, "3A", 34, "2A", 16),
                        allQuotas),
                new Train("16216", "Chamundi Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "06:45", "09:40", "02h 55m",
                        Map.of("CC", 290.0, "SL", 145.0, "3A", 480.0),
                        Map.of("CC", 65, "SL", 95, "3A", 30),
                        allQuotas),
                new Train("16215", "Chamundi Express", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "18:15", "21:10", "02h 55m",
                        Map.of("CC", 290.0, "SL", 145.0, "3A", 480.0),
                        Map.of("CC", 62, "SL", 92, "3A", 28),
                        allQuotas),
                new Train("20607", "Mysuru Vande Bharat Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "13:05", "14:50", "01h 45m",
                        Map.of("CC", 595.0, "1A", 1150.0),
                        Map.of("CC", 78, "1A", 14),
                        allQuotas),
                new Train("20608", "Bengaluru-Mysuru Vande Bharat", "Bengaluru City (SBC)", "Mysuru Jn (MYS)",
                        "10:20", "12:15", "01h 55m",
                        Map.of("CC", 595.0, "1A", 1150.0),
                        Map.of("CC", 74, "1A", 14),
                        allQuotas),
                new Train("16589", "Rani Chennamma Express", "Bengaluru City (SBC)", "Pune Jn (PUNE)",
                        "23:00", "16:20", "17h 20m",
                        Map.of("SL", 470.0, "3A", 1240.0, "2A", 1790.0, "1A", 3010.0),
                        Map.of("SL", 86, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("16590", "Rani Chennamma Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "14:10", "06:45", "16h 35m",
                        Map.of("SL", 470.0, "3A", 1240.0, "2A", 1790.0, "1A", 3010.0),
                        Map.of("SL", 84, "3A", 40, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("11013", "LTT Coimbatore Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "01:55", "21:50", "19h 55m",
                        Map.of("SL", 450.0, "3A", 1190.0, "2A", 1720.0),
                        Map.of("SL", 90, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("11301", "Udyan Express", "Mumbai CSMT (CSMT)", "Bengaluru City (SBC)",
                        "08:10", "05:50", "21h 40m",
                        Map.of("SL", 520.0, "3A", 1360.0, "2A", 1960.0, "1A", 3290.0),
                        Map.of("SL", 88, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("11302", "Udyan Express", "Bengaluru City (SBC)", "Mumbai CSMT (CSMT)",
                        "20:40", "20:15", "23h 35m",
                        Map.of("SL", 520.0, "3A", 1360.0, "2A", 1960.0, "1A", 3290.0),
                        Map.of("SL", 86, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12785", "Kacheguda Bengaluru SF", "Hyderabad Deccan (HYB)", "Bengaluru City (SBC)",
                        "19:05", "06:25", "11h 20m",
                        Map.of("SL", 380.0, "3A", 990.0, "2A", 1430.0, "1A", 2390.0),
                        Map.of("SL", 92, "3A", 46, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12786", "Bengaluru Kacheguda SF", "Bengaluru City (SBC)", "Hyderabad Deccan (HYB)",
                        "18:20", "05:40", "11h 20m",
                        Map.of("SL", 380.0, "3A", 990.0, "2A", 1430.0, "1A", 2390.0),
                        Map.of("SL", 90, "3A", 44, "2A", 20, "1A", 6),
                        allQuotas),
                new Train("12009", "Mumbai Ahmedabad Shatabdi", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "06:20", "12:45", "06h 25m",
                        Map.of("CC", 980.0, "1A", 1940.0),
                        Map.of("CC", 70, "1A", 12),
                        allQuotas),
                new Train("12010", "Ahmedabad Mumbai Shatabdi", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "15:10", "21:35", "06h 25m",
                        Map.of("CC", 980.0, "1A", 1940.0),
                        Map.of("CC", 68, "1A", 12),
                        allQuotas),
                new Train("12779", "Goa Express", "Pune Jn (PUNE)", "New Delhi (NDLS)",
                        "04:30", "06:25", "25h 55m",
                        Map.of("SL", 640.0, "3A", 1680.0, "2A", 2420.0),
                        Map.of("SL", 84, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12780", "Goa Express", "New Delhi (NDLS)", "Pune Jn (PUNE)",
                        "15:15", "16:30", "25h 15m",
                        Map.of("SL", 640.0, "3A", 1680.0, "2A", 2420.0),
                        Map.of("SL", 82, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("12623", "Chennai Trivandrum Mail", "Chennai Central (MAS)", "Thiruvananthapuram (TVC)",
                        "19:45", "11:45", "16h 00m",
                        Map.of("SL", 480.0, "3A", 1260.0, "2A", 1820.0, "1A", 3080.0),
                        Map.of("SL", 88, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("16021", "Kaveri Express", "Chennai Central (MAS)", "Mysuru Jn (MYS)",
                        "21:15", "06:45", "09h 30m",
                        Map.of("SL", 340.0, "3A", 890.0, "2A", 1290.0),
                        Map.of("SL", 92, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("16022", "Kaveri Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "21:00", "23:45", "02h 45m",
                        Map.of("SL", 150.0, "3A", 490.0, "2A", 720.0),
                        Map.of("SL", 94, "3A", 42, "2A", 18),
                        allQuotas),
                new Train("16535", "Gol Gumbaz Express", "Mysuru Jn (MYS)", "Bengaluru City (SBC)",
                        "15:45", "18:35", "02h 50m",
                        Map.of("SL", 155.0, "3A", 495.0, "2A", 740.0),
                        Map.of("SL", 88, "3A", 36, "2A", 14),
                        allQuotas),
                new Train("11005", "Chalukya Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "00:50", "19:30", "18h 40m",
                        Map.of("SL", 460.0, "3A", 1210.0, "2A", 1750.0),
                        Map.of("SL", 86, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("16505", "Gandhidham SBC Express", "Pune Jn (PUNE)", "Bengaluru City (SBC)",
                        "07:20", "03:45", "20h 25m",
                        Map.of("SL", 455.0, "3A", 1200.0, "2A", 1740.0),
                        Map.of("SL", 84, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("11014", "Coimbatore LTT Express", "Bengaluru City (SBC)", "Pune Jn (PUNE)",
                        "16:00", "10:45", "18h 45m",
                        Map.of("SL", 450.0, "3A", 1190.0, "2A", 1720.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("12639", "Brindavan Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "07:40", "13:40", "06h 00m",
                        Map.of("CC", 530.0, "SL", 260.0),
                        Map.of("CC", 75, "SL", 90),
                        allQuotas),
                new Train("12640", "Brindavan Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "15:10", "21:05", "05h 55m",
                        Map.of("CC", 530.0, "SL", 260.0),
                        Map.of("CC", 74, "SL", 88),
                        allQuotas),
                new Train("12607", "Lalbagh Express", "Chennai Central (MAS)", "Bengaluru City (SBC)",
                        "15:30", "21:35", "06h 05m",
                        Map.of("CC", 520.0, "SL", 255.0),
                        Map.of("CC", 72, "SL", 85),
                        allQuotas),
                new Train("12608", "Lalbagh Express", "Bengaluru City (SBC)", "Chennai Central (MAS)",
                        "06:20", "12:15", "05h 55m",
                        Map.of("CC", 520.0, "SL", 255.0),
                        Map.of("CC", 70, "SL", 84),
                        allQuotas),
                new Train("22209", "Mumbai New Delhi Duronto", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "23:00", "15:55", "16h 55m",
                        Map.of("3A", 1490.0, "2A", 2190.0, "1A", 3690.0),
                        Map.of("3A", 42, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12925", "Paschim Express", "Mumbai Central (MMCT)", "New Delhi (NDLS)",
                        "11:30", "10:40", "23h 10m",
                        Map.of("SL", 610.0, "3A", 1190.0, "2A", 1740.0),
                        Map.of("SL", 85, "3A", 40, "2A", 18),
                        allQuotas),
                new Train("12841", "Coromandel Express", "Howrah Jn (HWH)", "Chennai Central (MAS)",
                        "15:20", "16:50", "25h 30m",
                        Map.of("SL", 670.0, "3A", 1620.0, "2A", 2360.0, "1A", 3980.0),
                        Map.of("SL", 90, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12842", "Coromandel Express", "Chennai Central (MAS)", "Howrah Jn (HWH)",
                        "07:00", "10:30", "27h 30m",
                        Map.of("SL", 670.0, "3A", 1620.0, "2A", 2360.0, "1A", 3980.0),
                        Map.of("SL", 88, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12309", "Rajendra Nagar Tejas Rajdhani", "Patna Jn (PNBE)", "New Delhi (NDLS)",
                        "19:10", "07:40", "12h 30m",
                        Map.of("3A", 1620.0, "2A", 2340.0, "1A", 3890.0),
                        Map.of("3A", 44, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("12310", "New Delhi Patna Tejas Rajdhani", "New Delhi (NDLS)", "Patna Jn (PNBE)",
                        "17:10", "04:40", "11h 30m",
                        Map.of("3A", 1620.0, "2A", 2340.0, "1A", 3890.0),
                        Map.of("3A", 42, "2A", 20, "1A", 8),
                        allQuotas),
                new Train("17013", "Pune Hyderabad Express", "Pune Jn (PUNE)", "Hyderabad Deccan (HYB)",
                        "14:20", "03:40", "13h 20m",
                        Map.of("SL", 390.0, "3A", 990.0, "2A", 1450.0),
                        Map.of("SL", 86, "3A", 38, "2A", 16),
                        allQuotas),
                new Train("17014", "Hyderabad Pune Express", "Hyderabad Deccan (HYB)", "Pune Jn (PUNE)",
                        "22:45", "11:20", "12h 35m",
                        Map.of("SL", 390.0, "3A", 990.0, "2A", 1450.0),
                        Map.of("SL", 84, "3A", 36, "2A", 16),
                        allQuotas),
                new Train("12901", "Gujarat Mail", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "21:40", "05:50", "08h 10m",
                        Map.of("SL", 320.0, "3A", 840.0, "2A", 1210.0, "1A", 2040.0),
                        Map.of("SL", 92, "3A", 44, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12902", "Gujarat Mail", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "22:50", "06:15", "07h 25m",
                        Map.of("SL", 320.0, "3A", 840.0, "2A", 1210.0, "1A", 2040.0),
                        Map.of("SL", 90, "3A", 42, "2A", 18, "1A", 6),
                        allQuotas),
                new Train("12934", "Karnavati Express", "Ahmedabad Jn (ADI)", "Mumbai Central (MMCT)",
                        "05:00", "12:35", "07h 35m",
                        Map.of("CC", 670.0, "SL", 290.0),
                        Map.of("CC", 76, "SL", 90),
                        allQuotas),
                new Train("12933", "Karnavati Express", "Mumbai Central (MMCT)", "Ahmedabad Jn (ADI)",
                        "13:40", "21:20", "07h 40m",
                        Map.of("CC", 670.0, "SL", 290.0),
                        Map.of("CC", 74, "SL", 88),
                        allQuotas),
                new Train("22954", "Gujarat SF Express", "Ahmedabad Jn (ADI)", "Mumbai CSMT (CSMT)",
                        "07:10", "15:25", "08h 15m",
                        Map.of("SL", 310.0, "3A", 820.0, "2A", 1190.0),
                        Map.of("SL", 88, "3A", 40, "2A", 16),
                        allQuotas),
                new Train("22953", "Gujarat SF Express", "Mumbai CSMT (CSMT)", "Ahmedabad Jn (ADI)",
                        "05:40", "14:15", "08h 35m",
                        Map.of("SL", 310.0, "3A", 820.0, "2A", 1190.0),
                        Map.of("SL", 86, "3A", 38, "2A", 16),
                        allQuotas)
        );

        List<Train> allTrains = new java.util.ArrayList<>(sampleTrains);
        // Add bidirectional intercity/express connections across remaining major Indian hubs
        addCorridorPair(allTrains, "12113", "12114", "Pune Nagpur Garib Rath", "Pune Jn (PUNE)", "Nagpur Jn (NGP)", "17:40", "09:10", "15h 30m", 410.0, 980.0, 1420.0, allQuotas);
        addCorridorPair(allTrains, "12289", "12290", "Mumbai Nagpur Duronto", "Mumbai CSMT (CSMT)", "Nagpur Jn (NGP)", "20:15", "07:20", "11h 05m", 390.0, 960.0, 1390.0, allQuotas);
        addCorridorPair(allTrains, "12859", "12860", "Gitanjali Express", "Mumbai CSMT (CSMT)", "Howrah Jn (HWH)", "06:00", "12:30", "30h 30m", 720.0, 1840.0, 2680.0, allQuotas);
        addCorridorPair(allTrains, "12101", "12102", "Jnaneswari Express", "Mumbai CSMT (CSMT)", "Howrah Jn (HWH)", "20:35", "03:45", "31h 10m", 710.0, 1810.0, 2640.0, allQuotas);
        addCorridorPair(allTrains, "12163", "12164", "Chennai Express", "Mumbai CSMT (CSMT)", "Chennai Central (MAS)", "18:45", "19:45", "25h 00m", 580.0, 1490.0, 2180.0, allQuotas);
        addCorridorPair(allTrains, "22159", "22160", "Mumbai Chennai SF Express", "Mumbai CSMT (CSMT)", "Chennai Central (MAS)", "12:45", "10:55", "22h 10m", 560.0, 1450.0, 2120.0, allQuotas);
        addCorridorPair(allTrains, "12701", "12702", "Hussainsagar Express", "Mumbai CSMT (CSMT)", "Hyderabad Deccan (HYB)", "21:50", "12:05", "14h 15m", 410.0, 1080.0, 1560.0, allQuotas);
        addCorridorPair(allTrains, "12955", "12956", "Jaipur Superfast Express", "Mumbai Central (MMCT)", "Jaipur Jn (JP)", "19:05", "12:15", "17h 10m", 510.0, 1340.0, 1950.0, allQuotas);
        addCorridorPair(allTrains, "12979", "12980", "Bandra Jaipur SF Express", "Mumbai Central (MMCT)", "Jaipur Jn (JP)", "17:05", "10:05", "17h 00m", 520.0, 1360.0, 1980.0, allQuotas);
        addCorridorPair(allTrains, "12921", "12922", "Flying Ranee Express", "Mumbai Central (MMCT)", "Surat (ST)", "17:55", "22:35", "04h 40m", 210.0, 560.0, 840.0, allQuotas);
        addCorridorPair(allTrains, "12935", "12936", "Bandra Surat Intercity", "Mumbai Central (MMCT)", "Surat (ST)", "06:50", "11:25", "04h 35m", 205.0, 540.0, 810.0, allQuotas);
        addCorridorPair(allTrains, "19011", "19012", "Gujarat Express", "Surat (ST)", "Ahmedabad Jn (ADI)", "10:25", "14:20", "03h 55m", 190.0, 510.0, 760.0, allQuotas);
        addCorridorPair(allTrains, "12676", "12675B", "Kovai Return Express", "Coimbatore Jn (CBE)", "Chennai Central (MAS)", "15:15", "22:50", "07h 35m", 310.0, 820.0, 1210.0, allQuotas);
        addCorridorPair(allTrains, "12677", "12678B", "Ernakulam Bengaluru SF", "Ernakulam Jn (ERS)", "Bengaluru City (SBC)", "09:10", "19:50", "10h 40m", 340.0, 890.0, 1290.0, allQuotas);
        addCorridorPair(allTrains, "12624", "12623B", "Trivandrum Chennai Mail", "Thiruvananthapuram (TVC)", "Chennai Central (MAS)", "15:00", "07:40", "16h 40m", 480.0, 1260.0, 1820.0, allQuotas);
        addCorridorPair(allTrains, "12625", "12626", "Kerala Express", "Thiruvananthapuram (TVC)", "New Delhi (NDLS)", "12:30", "13:10", "48h 40m", 980.0, 2490.0, 3590.0, allQuotas);
        addCorridorPair(allTrains, "12739", "12740", "Garib Rath Express", "Visakhapatnam (VSKP)", "Secunderabad Jn (SC)", "20:40", "07:50", "11h 10m", 390.0, 890.0, 1340.0, allQuotas);
        addCorridorPair(allTrains, "12805", "12806", "Janmabhoomi Express", "Visakhapatnam (VSKP)", "Secunderabad Jn (SC)", "06:20", "19:40", "13h 20m", 370.0, 940.0, 1380.0, allQuotas);
        addCorridorPair(allTrains, "12711", "12712", "Pinakini Express", "Vijayawada Jn (BZA)", "Chennai Central (MAS)", "06:00", "13:05", "07h 05m", 280.0, 740.0, 1120.0, allQuotas);
        addCorridorPair(allTrains, "12795", "12796", "Vijayawada Lingampalli SF", "Vijayawada Jn (BZA)", "Hyderabad Deccan (HYB)", "17:30", "22:45", "05h 15m", 240.0, 640.0, 960.0, allQuotas);
        addCorridorPair(allTrains, "12005", "12006", "Kalka Shatabdi Express", "New Delhi (NDLS)", "Chandigarh Jn (CDG)", "17:15", "20:30", "03h 15m", 260.0, 680.0, 1020.0, allQuotas);
        addCorridorPair(allTrains, "12011", "12012", "Chandigarh Shatabdi", "New Delhi (NDLS)", "Chandigarh Jn (CDG)", "07:40", "11:05", "03h 25m", 260.0, 680.0, 1020.0, allQuotas);
        addCorridorPair(allTrains, "12013", "12014B", "Amritsar New Delhi Shatabdi", "Amritsar Jn (ASR)", "New Delhi (NDLS)", "04:55", "11:05", "06h 10m", 320.0, 840.0, 1240.0, allQuotas);
        addCorridorPair(allTrains, "22435", "22436B", "Varanasi New Delhi Vande Bharat", "Varanasi Jn (BSB)", "New Delhi (NDLS)", "15:00", "23:00", "08h 00m", 440.0, 1180.0, 1740.0, allQuotas);
        addCorridorPair(allTrains, "12423", "12424B", "Guwahati New Delhi Rajdhani", "Guwahati (GHY)", "New Delhi (NDLS)", "06:45", "10:30", "27h 45m", 820.0, 2180.0, 3140.0, allQuotas);
        addCorridorPair(allTrains, "22824", "22823B", "New Delhi Bhubaneswar Rajdhani", "New Delhi (NDLS)", "Bhubaneswar (BBS)", "17:05", "17:25", "24h 20m", 780.0, 1980.0, 2890.0, allQuotas);
        addCorridorPair(allTrains, "12843", "12844", "Puri Ahmedabad Express", "Bhubaneswar (BBS)", "Ahmedabad Jn (ADI)", "18:30", "06:15", "35h 45m", 740.0, 1890.0, 2720.0, allQuotas);
        addCorridorPair(allTrains, "12967", "12968", "Jaipur Chennai SF Express", "Jaipur Jn (JP)", "Chennai Central (MAS)", "19:35", "08:15", "36h 40m", 780.0, 1990.0, 2860.0, allQuotas);
        addCorridorPair(allTrains, "12975", "12976", "Mysuru Jaipur SF Express", "Mysuru Jn (MYS)", "Jaipur Jn (JP)", "10:30", "06:45", "44h 15m", 860.0, 2180.0, 3140.0, allQuotas);
        addCorridorPair(allTrains, "12649", "12650", "Karnataka Sampark Kranti", "Bengaluru City (SBC)", "New Delhi (NDLS)", "13:50", "08:10", "42h 20m", 820.0, 1860.0, 2740.0, allQuotas);
        addCorridorPair(allTrains, "12193", "12194", "Bhopal Pune SF Express", "Bhopal Jn (BPL)", "Pune Jn (PUNE)", "19:40", "11:15", "15h 35m", 440.0, 1140.0, 1650.0, allQuotas);
        addCorridorPair(allTrains, "12103", "12104", "Pune Lucknow SF Express", "Pune Jn (PUNE)", "Lucknow Charbagh (LKO)", "16:15", "18:50", "26h 35m", 620.0, 1610.0, 2320.0, allQuotas);

        ensureAllStationPairsCovered(allTrains, allQuotas);

        if (trainRepository.count() == 0) {
            trainRepository.saveAll(allTrains);
            log.info("Seeded {} demo trains into railway_db.trains", allTrains.size());
        } else {
            java.util.Set<String> existingNumbers = trainRepository.findAll().stream()
                    .map(Train::getTrainNumber)
                    .collect(java.util.stream.Collectors.toSet());
            List<Train> toInsert = allTrains.stream()
                    .filter(t -> !existingNumbers.contains(t.getTrainNumber()))
                    .toList();
            if (!toInsert.isEmpty()) {
                trainRepository.saveAll(toInsert);
                log.info("Added {} demo trains into railway_db.trains", toInsert.size());
            }
        }
    }

    private void ensureAllStationPairsCovered(List<Train> allTrains, List<String> quotas) {
        List<RailwayInfoService.StationInfo> stations = railwayInfoService.getAllStations();
        Map<String, Integer> pairCounts = new java.util.HashMap<>();
        for (Train t : allTrains) {
            pairCounts.merge(t.getSource() + "->" + t.getDestination(), 1, Integer::sum);
        }
        int seq = 30001;
        for (RailwayInfoService.StationInfo src : stations) {
            for (RailwayInfoService.StationInfo dst : stations) {
                if (src.code().equals(dst.code())) continue;
                String key = src.displayName() + "->" + dst.displayName();
                int count = pairCounts.getOrDefault(key, 0);
                String shortRoute = src.name().split(" ")[0] + " - " + dst.name().split(" ")[0];
                if (count < 1) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Superfast Express",
                            src.displayName(), dst.displayName(), "06:30", "18:45", "12h 15m",
                            Map.of("SL", 420.0, "3A", 1090.0, "2A", 1580.0, "1A", 2680.0, "CC", 740.0),
                            Map.of("SL", 85, "3A", 40, "2A", 18, "1A", 6, "CC", 60), quotas));
                    count++;
                }
                if (count < 2) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Overnight Mail",
                            src.displayName(), dst.displayName(), "21:15", "09:40", "12h 25m",
                            Map.of("SL", 390.0, "3A", 1020.0, "2A", 1490.0, "1A", 2520.0),
                            Map.of("SL", 90, "3A", 42, "2A", 16, "1A", 6), quotas));
                    count++;
                }
                if (count < 3) {
                    allTrains.add(new Train(String.valueOf(seq++), shortRoute + " Intercity Express",
                            src.displayName(), dst.displayName(), "13:10", "23:55", "10h 45m",
                            Map.of("SL", 450.0, "3A", 1150.0, "2A", 1660.0, "CC", 790.0),
                            Map.of("SL", 82, "3A", 38, "2A", 16, "CC", 65), quotas));
                }
            }
        }
    }

    private void addCorridorPair(List<Train> list, String upNum, String downNum, String name,
                                 String stationA, String stationB, String depTime, String arrTime, String duration,
                                 double slFare, double threeAFare, double twoAFare, List<String> quotas) {
        list.add(new Train(upNum, name, stationA, stationB, depTime, arrTime, duration,
                Map.of("SL", slFare, "3A", threeAFare, "2A", twoAFare),
                Map.of("SL", 88, "3A", 40, "2A", 16), quotas));
        list.add(new Train(downNum, name, stationB, stationA, depTime, arrTime, duration,
                Map.of("SL", slFare, "3A", threeAFare, "2A", twoAFare),
                Map.of("SL", 86, "3A", 38, "2A", 16), quotas));
    }

    private void seedDemoWalletIfMissing() {
        if (walletRepository.findByUserId(defaultUserId).isEmpty()) {
            walletRepository.save(new Wallet(defaultUserId, initialBalance));
            log.info("Created demo wallet for user '{}' with initial balance INR {}", defaultUserId, initialBalance);
        }
    }

    private void seedPassengersIfEmpty() {
        if (passengerRepository.count() > 0) {
            return;
        }
        List<Passenger> samplePassengers = List.of(
                new Passenger("Rajesh Kumar", 54, "MALE", "LOWER", "protected-father@demo.local", "Father"),
                new Passenger("Sunita Devi", 50, "FEMALE", "LOWER", "protected-mother@demo.local", "Mother"),
                new Passenger("Arjun Mehta", 24, "MALE", "SIDE_LOWER", "protected-friend1@demo.local", "Friend 1"),
                new Passenger("Priya Sharma", 23, "FEMALE", "UPPER", "protected-friend2@demo.local", "Friend 2"),
                new Passenger("Vijay Kumar", 22, "MALE", "SIDE_UPPER", "protected-self@demo.local", "Self")
        );
        passengerRepository.saveAll(samplePassengers);
        log.info("Seeded {} sample passenger profiles into railway_db.passengers", samplePassengers.size());
    }
}
