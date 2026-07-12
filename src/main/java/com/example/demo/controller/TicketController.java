package com.example.demo.controller;

import com.example.demo.dto.ApiResponse;
import com.example.demo.dto.TicketRequest;
import com.example.demo.dto.TicketResponse;
import com.example.demo.service.ParkingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tickets")
public class TicketController {

    @Autowired
    private ParkingService parkingService;

    @PostMapping("/check-in")
    public ApiResponse<TicketResponse> checkIn(@RequestBody TicketRequest request) {
        TicketResponse response = parkingService.checkIn(request);
        return ApiResponse.<TicketResponse>builder()
                .success(true)
                .message("Check-in successful")
                .data(response)
                .build();
    }

    @PutMapping("/check-out/{vehicleId}")
    public ApiResponse<TicketResponse> checkOut(@PathVariable("vehicleId") Long vehicleId) {
        TicketResponse response = parkingService.checkOut(vehicleId);
        return ApiResponse.<TicketResponse>builder()
                .success(true)
                .message("Check-out successful")
                .data(response)
                .build();
    }
}
