package com.example.demo;

import com.example.demo.dto.PageResponse;
import com.example.demo.dto.TicketRequest;
import com.example.demo.dto.TicketResponse;
import com.example.demo.dto.VehicleCreateRequest;
import com.example.demo.dto.VehicleResponse;
import com.example.demo.entity.Vehicle;
import com.example.demo.entity.VehicleType;
import com.example.demo.entity.Zone;
import com.example.demo.repository.ParkingTicketRepository;
import com.example.demo.repository.VehicleRepository;
import com.example.demo.repository.ZoneRepository;
import com.example.demo.service.ParkingService;
import com.example.demo.service.VehicleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DemoApplicationTests {

	@Autowired
	private DataSource dataSource;

	@Autowired
	private VehicleService vehicleService;

	@Autowired
	private VehicleRepository vehicleRepository;

	@Autowired
	private ZoneRepository zoneRepository;

	@Autowired
	private ParkingTicketRepository parkingTicketRepository;

	@Autowired
	private ParkingService parkingService;

	@Test
	void contextLoads() throws Exception {
		// 1. Verify schema configuration
		try (Connection connection = dataSource.getConnection()) {
			DatabaseMetaData metaData = connection.getMetaData();
			System.out.println("--- VERIFYING TABLES ---");
			try (ResultSet tables = metaData.getTables(null, "public", "vehicles", new String[]{"TABLE"})) {
				if (tables.next()) {
					System.out.println("Table vehicles exists!");
				} else {
					fail("Table vehicles does not exist!");
				}
			}
		}

		// 2. Clear old data for test consistency
		parkingTicketRepository.deleteAll();
		vehicleRepository.deleteAll();
		zoneRepository.deleteAll();

		// 3. Create test vehicles and zones
		VehicleResponse v1 = vehicleService.createVehicle(new VehicleCreateRequest("18A-11111", "Red", VehicleType.CAR));
		VehicleResponse v2 = vehicleService.createVehicle(new VehicleCreateRequest("18B-22222", "Blue", VehicleType.BIKE));
		VehicleResponse v3 = vehicleService.createVehicle(new VehicleCreateRequest("18C-33333", "Black", VehicleType.CAR));

		Zone zoneA = Zone.builder()
				.name("Khu A")
				.capacity(2)
				.occupiedSpots(0)
				.build();
		zoneA = zoneRepository.save(zoneA);
		Long zoneId = zoneA.getId();

		System.out.println("--- TESTING CHECK-IN AND CHECK-OUT ---");
		
		// Test 3.1: Check-in v1 (Should succeed)
		TicketResponse ticket1 = parkingService.checkIn(new TicketRequest(v1.getId(), zoneId));
		assertNotNull(ticket1.getId());
		assertNotNull(ticket1.getCheckInTime());
		assertNull(ticket1.getCheckOutTime());
		
		// Verify zone occupiedSpots updated to 1
		Zone zoneAfterV1 = zoneRepository.findById(zoneId).orElseThrow();
		assertEquals(1, zoneAfterV1.getOccupiedSpots());
		System.out.println("Check-in v1 success, zone spots: " + zoneAfterV1.getOccupiedSpots());

		// Test 3.2: Duplicate check-in v1 (Should fail)
		assertThrows(IllegalStateException.class, () -> {
			parkingService.checkIn(new TicketRequest(v1.getId(), zoneId));
		});
		System.out.println("Duplicate check-in v1 correctly blocked.");

		// Test 3.3: Check-in v2 (Should succeed)
		TicketResponse ticket2 = parkingService.checkIn(new TicketRequest(v2.getId(), zoneId));
		assertNotNull(ticket2.getId());
		
		// Verify zone occupiedSpots updated to 2 (Zone now full)
		Zone zoneAfterV2 = zoneRepository.findById(zoneId).orElseThrow();
		assertEquals(2, zoneAfterV2.getOccupiedSpots());
		System.out.println("Check-in v2 success, zone spots: " + zoneAfterV2.getOccupiedSpots() + " (full)");

		// Test 3.4: Check-in v3 to full zone (Should fail)
		assertThrows(IllegalStateException.class, () -> {
			parkingService.checkIn(new TicketRequest(v3.getId(), zoneId));
		});
		System.out.println("Check-in to full zone correctly blocked.");

		// Test 3.5: Check-out v1 (Should succeed)
		TicketResponse checkoutV1 = parkingService.checkOut(v1.getId());
		assertNotNull(checkoutV1.getCheckOutTime());
		
		// Verify zone occupiedSpots updated to 1
		Zone zoneAfterCheckoutV1 = zoneRepository.findById(zoneId).orElseThrow();
		assertEquals(1, zoneAfterCheckoutV1.getOccupiedSpots());
		System.out.println("Check-out v1 success, zone spots: " + zoneAfterCheckoutV1.getOccupiedSpots());

		// Test 3.6: Check-out v1 again (Should fail as it's already checked-out)
		assertThrows(IllegalArgumentException.class, () -> {
			parkingService.checkOut(v1.getId());
		});
		System.out.println("Double check-out correctly blocked.");

		System.out.println("--- ALL CHECK-IN/OUT TESTS PASSED SUCCESSFULLY ---");
	}

}



