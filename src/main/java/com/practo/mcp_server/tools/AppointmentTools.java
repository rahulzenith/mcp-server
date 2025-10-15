package com.practo.mcp_server.tools;

import org.springframework.ai.tool.annotation.Tool;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class AppointmentTools {

  private static final Map<String, Map<String, Object>> APPOINTMENTS = new ConcurrentHashMap<>();

  @Tool(
      name = "check_availability",
      description =
          "Check available time slots for a doctor and specialty on a given date. Returns 24-hour HH:mm times.")
  public Map<String, Object> checkAvailability(String doctorName, String specialty, String date) {
    // Demo implementation: vary slots slightly by specialty
    List<String> slots =
        switch (specialty == null ? "" : specialty.toLowerCase()) {
          case "cardiology" -> List.of("09:30", "11:00", "15:30");
          case "dermatology" -> List.of("10:00", "13:00", "16:00");
          default -> List.of("10:00", "14:00", "16:00");
        };
    return Map.of(
        "doctorName", doctorName,
        "specialty", specialty,
        "date", date,
        "slots", slots);
  }

  @Tool(
      name = "book_appointment",
      description =
          "Book an appointment after confirming availability. Requires customerName, contactInfo, doctorName, specialty, appointmentDate (YYYY-MM-DD), appointmentTime (HH:mm 24h)")
  public Map<String, Object> bookAppointment(
      String customerName,
      String contactInfo,
      String doctorName,
      String specialty,
      String appointmentDate,
      String appointmentTime) {
    String id = UUID.randomUUID().toString();
    Map<String, Object> booking =
        Map.of(
            "id", id,
            "customerName", customerName,
            "contactInfo", contactInfo,
            "doctorName", doctorName,
            "specialty", specialty,
            "appointmentDate", appointmentDate,
            "appointmentTime", appointmentTime,
            "status", "CONFIRMED");
    APPOINTMENTS.put(id, booking);
    return booking;
  }

  @Tool(name = "get_appointment_details", description = "Get appointment details by appointmentId.")
  public Map<String, Object> getAppointmentDetails(String appointmentId) {
    Map<String, Object> booking = APPOINTMENTS.get(appointmentId);
    if (booking == null) {
      return Map.of(
          "found", false, "appointmentId", appointmentId, "message", "Appointment not found");
    }
    return Map.of("found", true, "appointment", booking);
  }

  @Tool(
      name = "cancel_appointment",
      description = "Cancel an existing appointment by appointmentId.")
  public Map<String, Object> cancelAppointment(String appointmentId) {
    Map<String, Object> booking = APPOINTMENTS.remove(appointmentId);
    if (booking == null) {
      return Map.of(
          "cancelled", false, "appointmentId", appointmentId, "message", "Appointment not found");
    }
    return Map.of("cancelled", true, "appointmentId", appointmentId);
  }
}
