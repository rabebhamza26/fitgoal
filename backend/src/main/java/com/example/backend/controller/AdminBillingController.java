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
import com.example.backend.service.AdminBillingService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/billing")
public class AdminBillingController {
	private final AdminBillingService service;
	public AdminBillingController(AdminBillingService service){this.service=service;}
	@GetMapping("/plans") public List<GlobalPlan> plans(){return service.plans();}
	@PostMapping("/plans") public GlobalPlan createPlan(@Valid @RequestBody PlanRequest r){return service.createPlan(r);}
	@PutMapping("/plans/{id}") public GlobalPlan updatePlan(@PathVariable long id,@Valid @RequestBody PlanRequest r){return service.updatePlan(id,r);}
	@DeleteMapping("/plans/{id}") public ResponseEntity<Void> deletePlan(@PathVariable long id){service.deletePlan(id);return ResponseEntity.noContent().build();}
	@GetMapping("/discounts") public List<DiscountCode> discounts(){return service.discounts();}
	@PostMapping("/discounts") public DiscountCode createDiscount(@Valid @RequestBody DiscountRequest r){return service.createDiscount(r);}
	@PutMapping("/discounts/{id}") public DiscountCode updateDiscount(@PathVariable long id,@Valid @RequestBody DiscountRequest r){return service.updateDiscount(id,r);}
	@DeleteMapping("/discounts/{id}") public ResponseEntity<Void> deleteDiscount(@PathVariable long id){service.deleteDiscount(id);return ResponseEntity.noContent().build();}
	@GetMapping("/subscriptions") public List<GlobalSubscription> subscriptions(@RequestParam(required=false) String status,@RequestParam(required=false) String coach,@RequestParam(required=false) String customer,@RequestParam(required=false) Long planId){return service.subscriptions(status,coach,customer,planId);}
	@PostMapping("/subscriptions") public GlobalSubscription createSubscription(@Valid @RequestBody SubscriptionRequest r){return service.createSubscription(r);}
	@PatchMapping("/subscriptions/{id}") public GlobalSubscription changeSubscription(@PathVariable long id,@Valid @RequestBody SubscriptionChangeRequest r){return service.changeSubscription(id,r);}
	@GetMapping("/subscriptions/expiring") public List<GlobalSubscription> expiring(@RequestParam(defaultValue="30") int days){return service.expiring(Math.min(Math.max(days,0),365));}
	@GetMapping("/payments") public List<BillingPayment> payments(@RequestParam(required=false) String status,@RequestParam(required=false) String coach,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to,@RequestParam(defaultValue="false") boolean includeArchived){return service.payments(status,coach,from,to,includeArchived);}
	@PatchMapping("/payments/{id}") public BillingPayment paymentAction(@PathVariable long id,@Valid @RequestBody PaymentActionRequest r){return service.paymentAction(id,r);}
	@PostMapping("/payments/{id}/retry") public BillingPayment retryPayment(@PathVariable long id){return service.retryPayment(id);}
	@PostMapping("/payments/archive") public Map<String,Integer> archivePayments(@RequestParam LocalDate before){return Map.of("archived",service.archivePayments(before));}
	@GetMapping("/invoices") public List<BillingInvoice> invoices(){return service.invoices();}
	@GetMapping("/invoices/{id}") public BillingInvoice invoice(@PathVariable long id){return service.invoice(id);}
	@PostMapping("/invoices") public BillingInvoice createInvoice(@Valid @RequestBody InvoiceRequest r){return service.createInvoice(r);}
	@PutMapping("/invoices/{id}") public BillingInvoice correctInvoice(@PathVariable long id,@Valid @RequestBody InvoiceCorrectionRequest r){return service.correctInvoice(id,r);}
	@DeleteMapping("/invoices/{id}") public ResponseEntity<Void> deleteInvoice(@PathVariable long id){service.deleteInvoice(id);return ResponseEntity.noContent().build();}
	@PostMapping("/invoices/{id}/send") public ResponseEntity<Void> sendInvoice(@PathVariable long id){service.sendInvoice(id);return ResponseEntity.noContent().build();}
	@GetMapping("/gateways") public List<PaymentGateway> gateways(){return service.gateways();}
	@PostMapping("/gateways") public PaymentGateway createGateway(@Valid @RequestBody GatewayRequest r){return service.createGateway(r);}
	@PutMapping("/gateways/{id}") public PaymentGateway updateGateway(@PathVariable long id,@Valid @RequestBody GatewayRequest r){return service.updateGateway(id,r);}
	@GetMapping("/settings") public BillingSettings settings(){return service.getSettings();}
	@PutMapping("/settings") public BillingSettings settings(@Valid @RequestBody BillingSettingsRequest r){return service.updateSettings(r);}
	@GetMapping("/stats") public Map<String,Object> stats(){return service.stats();}
	@GetMapping(value="/export",produces="text/csv") public ResponseEntity<byte[]> export(){return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=fitgoal-finances.csv").contentType(new MediaType("text","csv")).body(service.export());}
}
