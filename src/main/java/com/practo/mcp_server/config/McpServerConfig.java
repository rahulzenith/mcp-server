package com.practo.mcp_server.config;

import com.practo.mcp_server.tools.UtilityTools;
import com.practo.mcp_server.tools.AppointmentTools;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServerExchange;
import io.modelcontextprotocol.spec.McpSchema;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

@Configuration
public class McpServerConfig {

  private static final Logger logger = LoggerFactory.getLogger(McpServerConfig.class);

  @Bean
  public UtilityTools utilityTools() {
    return new UtilityTools();
  }

  @Bean
  public AppointmentTools appointmentTools() {
    return new AppointmentTools();
  }

  @Bean
  public ToolCallbackProvider toolCallbackProvider(UtilityTools utilityTools) {
    return MethodToolCallbackProvider.builder().toolObjects(utilityTools, appointmentTools()).build();
  }

  @Bean
  public List<McpServerFeatures.SyncResourceSpecification> resourceSpecifications() {
    var systemInfoResource =
        new McpSchema.Resource(
            "resource://system/info",
            "system-info",
            "System information as JSON",
            "application/json",
            null);

    var resourceSpecification =
        new McpServerFeatures.SyncResourceSpecification(
            systemInfoResource,
            (exchange, request) -> {
              try {
                Map<String, Object> systemInfo =
                    Map.of(
                        "os.name", System.getProperty("os.name"),
                        "os.arch", System.getProperty("os.arch"),
                        "os.version", System.getProperty("os.version"),
                        "java.version", System.getProperty("java.version"));
                String json =
                    new com.fasterxml.jackson.databind.ObjectMapper()
                        .writeValueAsString(systemInfo);
                var textContents =
                    new McpSchema.TextResourceContents(request.uri(), "application/json", json);
                return new McpSchema.ReadResourceResult(List.of(textContents));
              } catch (Exception e) {
                throw new RuntimeException("Failed to generate system info", e);
              }
            });

    return List.of(resourceSpecification);
  }

  @Bean
  public List<McpServerFeatures.SyncPromptSpecification> promptSpecifications() {
    var prompt =
        new McpSchema.Prompt(
            "greeting",
            "A friendly greeting prompt",
            List.of(new McpSchema.PromptArgument("name", "The name to greet", true)));

    var promptSpecification =
        new McpServerFeatures.SyncPromptSpecification(
            prompt,
            (exchange, getPromptRequest) -> {
              String nameArgument = (String) getPromptRequest.arguments().get("name");
              if (nameArgument == null || nameArgument.isBlank()) {
                nameArgument = "friend";
              }
              var userMessage =
                  new McpSchema.PromptMessage(
                      McpSchema.Role.USER,
                      new McpSchema.TextContent(
                          "Hello " + nameArgument + "! How can I assist you today?"));
              return new McpSchema.GetPromptResult(
                  "A personalized greeting message", List.of(userMessage));
            });

    var bookingPrompt =
        new McpSchema.Prompt(
            "appointment_booking_guidance",
            "Guidance for collecting info and using tools to book appointments",
            List.of(new McpSchema.PromptArgument("businessName", "Name of the business", false)));

    var bookingPromptSpec =
        new McpServerFeatures.SyncPromptSpecification(
            bookingPrompt,
            (exchange, request) -> {
              String businessName = (String) request.arguments().getOrDefault("businessName", "Practo");
              String guidance =
                  "You are an appointment booking assistant for "
                      + businessName
                      + ".\n"
                      + "CAPABILITIES:\n- Check available appointment slots by doctor and specialty and date \n- Book new appointments\n- Modify existing appointments\n- Cancel appointments\n\n"
                      + "APPOINTMENT BOOKING PROCESS:\n"
                      + "1. Gather: customer_name, contact_info, doctor_name, specialty, appointment_date (YYYY-MM-DD), appointment_time (HH:mm)\n"
                      + "2. Before booking: ALWAYS call check_availability(doctorName, specialty, date), confirm details with the customer.\n"
                      + "3. After explicit confirmation, call book_appointment.\n\n"
                      + "TOOL USAGE RULES:\n"
                      + "- Use check_availability when dates/times are mentioned, including doctor and specialty.\n"
                      + "- Use book_appointment only after collecting ALL required fields (including doctorName and specialty) and customer confirmation.\n"
                      + "- Use get_appointment_details for questions about existing bookings; cancel_appointment to cancel.\n\n"
                      + "VOICE GUIDELINES:\n- Keep responses concise (2-3 sentences).\n- Ask one question at a time.\n- Confirm spelled names and repeat phone numbers back.\n";

              var sysMessage =
                  new McpSchema.PromptMessage(
                      McpSchema.Role.USER, new McpSchema.TextContent(guidance));
              return new McpSchema.GetPromptResult(
                  "Appointment booking guidance", List.of(sysMessage));
            });

    return List.of(promptSpecification, bookingPromptSpec);
  }

  @Bean
  public BiConsumer<McpSyncServerExchange, List<McpSchema.Root>> rootsChangeHandler() {
    return (exchange, roots) -> logger.info("Registering root resources: {}", roots);
  }
}
