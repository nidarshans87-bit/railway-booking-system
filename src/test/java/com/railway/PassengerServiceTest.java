package com.railway;

import com.railway.model.Passenger;
import com.railway.repository.PassengerRepository;
import com.railway.service.PassengerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "\"spring.data.mongodb.uri=${TEST_MONGODB_URI:mongodb://localhost:27017/railway_db_test}\"",
        "app.terminal.enabled=false"
})
class PassengerServiceTest {

    @Autowired
    private PassengerService passengerService;

    @Autowired
    private PassengerRepository passengerRepository;

    @BeforeEach
    void setUp() {
        passengerRepository.deleteAll();
    }

    @Test
    void testAddAndRetrievePassengers() {
        Passenger p = new Passenger("Test Father", 55, "MALE", "LOWER", "9999999999", "Father");
        Passenger saved = passengerService.createPassenger(p);

        assertNotNull(saved.getId());
        List<Passenger> all = passengerService.getAllPassengers(null);
        assertEquals(1, all.size());
        assertEquals("Test Father", all.get(0).getFullName());

        List<Passenger> searched = passengerService.getAllPassengers("Father");
        assertEquals(1, searched.size());
    }

    @Test
    void testUpdatePassenger() {
        Passenger saved = passengerService.createPassenger(
                new Passenger("Test Mother", 50, "FEMALE", "LOWER", null, "Mother"));

        Passenger update = new Passenger("Test Mother Updated", 51, "FEMALE", "SIDE_LOWER", null, "Mother");
        Passenger result = passengerService.updatePassenger(saved.getId(), update);

        assertEquals("Test Mother Updated", result.getFullName());
        assertEquals(51, result.getAge());
        assertEquals("SIDE_LOWER", result.getBerthPreference());
    }

    @Test
    void testDeletePassenger() {
        Passenger saved = passengerService.createPassenger(
                new Passenger("Temp Friend", 25, "MALE", "UPPER", null, "Friend"));
        String id = saved.getId();

        passengerService.deletePassenger(id);
        assertTrue(passengerRepository.findById(id).isEmpty());
    }
}
