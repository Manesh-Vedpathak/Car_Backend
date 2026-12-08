package com.carrental.controller;

import com.carrental.model.Car;
import com.carrental.repository.CarRepository;
import com.carrental.repository.BookingRepository;
import com.carrental.service.CarImageStorageService;

import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CarController {

    private final CarRepository cars;
    private final BookingRepository bookings;
    private final CarImageStorageService imageStorage;

    public CarController(
            CarRepository cars,
            BookingRepository bookings,
            CarImageStorageService imageStorage
    ) {
        this.cars = cars;
        this.bookings = bookings;
        this.imageStorage = imageStorage;
    }

    // =====================================
    // CUSTOMER - ACTIVE CARS ONLY
    // =====================================

    @GetMapping("/cars")
    public List<Car> publicCars() {
        return cars.findByActiveTrue();
    }

    // =====================================
    // CUSTOMER - CAR DETAILS
    // =====================================

    @GetMapping("/cars/{id}")
    public Car publicCar(@PathVariable Long id) {

        Car car = cars.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Car not found."
                ));

        if (!Boolean.TRUE.equals(car.getActive())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This car is currently unavailable due to servicing or maintenance."
            );
        }

        return car;
    }

    // =====================================
    // ADMIN - ALL CARS
    // =====================================

    @GetMapping("/admin/cars")
    public List<Car> all() {
        return cars.findAll();
    }

    // =====================================
    // ADMIN - ADD CAR
    // =====================================

    @PostMapping(
            value = "/admin/cars",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    @ResponseStatus(HttpStatus.CREATED)
    public Car create(
            @RequestPart("car") Car car,
            @RequestPart("image") MultipartFile image
    ) throws IOException {

        car.setId(null);

        String imageUrl = imageStorage.store(image);

        car.setImageUrl(imageUrl);

        if (car.getActive() == null) {
            car.setActive(true);
        }

        try {
            return cars.save(car);

        } catch (RuntimeException ex) {

            try {
                imageStorage.delete(imageUrl);
            } catch (IOException cleanupException) {
                ex.addSuppressed(cleanupException);
            }

            throw ex;
        }
    }

    // =====================================
    // ADMIN - UPDATE CAR
    // =====================================

    @PutMapping(
            value = "/admin/cars/{id}",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public Car update(
            @PathVariable Long id,
            @RequestPart("car") Car input,
            @RequestPart(value = "image", required = false)
            MultipartFile image
    ) throws IOException {

        Car car = cars.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Car not found."
                ));

        String oldImageUrl = car.getImageUrl();
        String newImageUrl = null;

        car.setName(input.getName());
        car.setCompany(input.getCompany());
        car.setSeats(input.getSeats());
        car.setAc(input.getAc());
        car.setFuelType(input.getFuelType());
        car.setTransmission(input.getTransmission());
        car.setPricePerDay(input.getPricePerDay());
        car.setDescription(input.getDescription());

        if (input.getActive() != null) {
            car.setActive(input.getActive());
        }

        if (image != null && !image.isEmpty()) {
            newImageUrl = imageStorage.store(image);
            car.setImageUrl(newImageUrl);
        }

        try {

            Car savedCar = cars.save(car);

            if (newImageUrl != null &&
                    !newImageUrl.equals(oldImageUrl)) {

                imageStorage.delete(oldImageUrl);
            }

            return savedCar;

        } catch (RuntimeException ex) {

            if (newImageUrl != null) {
                try {
                    imageStorage.delete(newImageUrl);
                } catch (IOException cleanupException) {
                    ex.addSuppressed(cleanupException);
                }
            }

            throw ex;
        }
    }

    // =====================================
    // ADMIN - ACTIVATE / DEACTIVATE
    // =====================================

    @PatchMapping("/admin/cars/{id}/availability")
    public Car updateAvailability(
            @PathVariable Long id,
            @RequestParam Boolean active
    ) {

        Car car = cars.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Car not found."
                ));

        car.setActive(active);

        return cars.save(car);
    }

    // =====================================
    // ADMIN - PERMANENT DELETE
    // =====================================

    @DeleteMapping("/admin/cars/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Long id
    ) throws IOException {

        Car car = cars.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Car not found."
                ));

        if (bookings.existsByCarId(id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This car has booking history and cannot be permanently deleted. Deactivate it instead."
            );
        }

        String imageUrl = car.getImageUrl();

        cars.delete(car);

        imageStorage.delete(imageUrl);

        return ResponseEntity.ok(
                Map.of(
                        "message",
                        "Car permanently deleted successfully."
                )
        );
    }
}