package com.example.backend.controller;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.backend.dto.admin.*;
import com.example.backend.entity.*;
import com.example.backend.service.AdminAnalyticsService;
import jakarta.validation.Valid;

@RestController @RequestMapping("/api/admin/analytics")
public class AdminAnalyticsController {
 private final AdminAnalyticsService service; public AdminAnalyticsController(AdminAnalyticsService service){this.service=service;}
 @GetMapping("/overview") public Map<String,Object> overview(@RequestParam(defaultValue="MONTH") String period){return service.overview(period);}
 @GetMapping("/rankings") public List<Map<String,Object>> rankings(@RequestParam(defaultValue="MONTH") String period){return service.rankings(period);}
 @GetMapping("/dashboards") public List<AnalyticsDashboard> dashboards(){return service.dashboards();}
 @PostMapping("/dashboards") public AnalyticsDashboard createDashboard(@Valid @RequestBody AnalyticsDashboardRequest r){return service.createDashboard(r);}
 @PutMapping("/dashboards/{id}") public AnalyticsDashboard updateDashboard(@PathVariable long id,@Valid @RequestBody AnalyticsDashboardRequest r){return service.updateDashboard(id,r);}
 @DeleteMapping("/dashboards/{id}") public ResponseEntity<Void> deleteDashboard(@PathVariable long id){service.deleteDashboard(id);return ResponseEntity.noContent().build();}
 @GetMapping("/schedules") public List<ScheduledAnalyticsReport> schedules(){return service.schedules();}
 @PostMapping("/schedules") public ScheduledAnalyticsReport createSchedule(@Valid @RequestBody ScheduledReportRequest r){return service.createSchedule(r);}
 @PutMapping("/schedules/{id}") public ScheduledAnalyticsReport updateSchedule(@PathVariable long id,@Valid @RequestBody ScheduledReportRequest r){return service.updateSchedule(id,r);}
 @DeleteMapping("/schedules/{id}") public ResponseEntity<Void> deleteSchedule(@PathVariable long id){service.deleteSchedule(id);return ResponseEntity.noContent().build();}
 @GetMapping("/alerts") public List<AnalyticsAlert> alerts(){return service.alerts();}
 @PostMapping("/alerts") public AnalyticsAlert createAlert(@Valid @RequestBody AnalyticsAlertRequest r){return service.createAlert(r);}
 @PutMapping("/alerts/{id}") public AnalyticsAlert updateAlert(@PathVariable long id,@Valid @RequestBody AnalyticsAlertRequest r){return service.updateAlert(id,r);}
 @DeleteMapping("/alerts/{id}") public ResponseEntity<Void> deleteAlert(@PathVariable long id){service.deleteAlert(id);return ResponseEntity.noContent().build();}
 @PostMapping(value="/reports/export",produces="text/csv") public ResponseEntity<byte[]> report(@Valid @RequestBody AnalyticsReportRequest r){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-analytics-report.csv").contentType(new MediaType("text","csv")).body(service.report(r.from(),r.to(),r.metrics()));}
 @GetMapping(value="/export",produces="text/csv") public ResponseEntity<byte[]> export(@RequestParam(defaultValue="MONTH") String period){var now=LocalDate.now();var from=switch(period.toUpperCase()){case "DAY"->now;case "WEEK"->now.minusDays(6);case "QUARTER"->now.minusMonths(3);case "YEAR"->now.withDayOfYear(1);default->now.withDayOfMonth(1);};return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-analytics.csv").contentType(new MediaType("text","csv")).body(service.report(from,now,"USERS,REVENUE,PAYMENTS,SUBSCRIPTIONS,CONVERSION"));}
 @PostMapping("/recalculate") public Map<String,Object> recalculate(@RequestParam(defaultValue="MONTH") String period){return service.overview(period);}
}
