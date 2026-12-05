package com.example.busbookingmanagement.application.dto.admin;
import com.example.busbookingmanagement.domain.model.Ticket;
public record ManifestPassengerResponse(String ticketCode,String bookingCode,String passengerName,String phone,String seatNumber,Ticket.Status status){}
