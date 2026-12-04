package dev.tripdesk.trip;

import dev.tripdesk.booking.Booking;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trips")
public class Trip {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String destination;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    private int nights;
    private int travellers;

    /** Optimistic locking: Hibernate adds "where version = ?" to every UPDATE. */
    @Version
    private Long version;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Booking> bookings = new ArrayList<>();

    protected Trip() {}

    public Trip(String destination, LocalDate startDate, int nights, int travellers) {
        this.destination = destination;
        this.startDate = startDate;
        this.nights = nights;
        this.travellers = travellers;
    }

    public void addBooking(Booking b) {
        bookings.add(b);
        b.setTrip(this);
    }

    public Long getId() { return id; }
    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public int getNights() { return nights; }
    public void setNights(int nights) { this.nights = nights; }
    public int getTravellers() { return travellers; }
    public void setTravellers(int travellers) { this.travellers = travellers; }
    public Long getVersion() { return version; }
    public List<Booking> getBookings() { return bookings; }
}
