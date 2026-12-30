package com.fresh.veggies;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.fresh.veggies.Entity.Owner;
import com.fresh.veggies.Entity.CommissionPurchase;
import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Repository.CommissionPurchaseRepo;
import com.fresh.veggies.Repository.OwnerRepo;
import com.fresh.veggies.Repository.SupplierCommissionPaymentRepo;
import com.fresh.veggies.Repository.SupplierRepo;
import com.fresh.veggies.Security.JwtUtil;

@SpringBootTest(properties = {
		"app.jwt.secret=local-test-secret-that-is-at-least-32-characters",
		"spring.datasource.url=jdbc:h2:mem:veggies_test;DB_CLOSE_DELAY=-1"
})
class VeggiesApplicationTests {
	@Autowired
	private AuthenticationManager authenticationManager;

	@Autowired
	private OwnerRepo ownerRepo;

	@Autowired
	private SupplierRepo supplierRepo;

	@Autowired
	private CommissionPurchaseRepo commissionPurchaseRepo;

	@Autowired
	private SupplierCommissionPaymentRepo supplierCommissionPaymentRepo;

	@Autowired
	private CrateEntryRepo crateEntryRepo;

	@Autowired
	private CustomerRepo customerRepo;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtUtil jwtUtil;

	@Test
	void contextLoads() {
	}

	@Test
	void ownerLoginIssuesValidToken() {
		Owner owner = new Owner();
		owner.setName("Test owner");
		owner.setEmail("owner@example.com");
		owner.setPassword(passwordEncoder.encode("owner-password"));
		owner = ownerRepo.save(owner);

		try {
			Authentication authentication = authenticationManager.authenticate(
					new UsernamePasswordAuthenticationToken(owner.getEmail(), "owner-password"));
			String token = jwtUtil.generateToken((UserDetails) authentication.getPrincipal());

			assertTrue(jwtUtil.isTokenValid(token, (UserDetails) authentication.getPrincipal()));
		} finally {
			ownerRepo.deleteById(owner.getId());
		}
	}

	@Test
	void searchCommissionpaymentReturnsCommissionTotalsForMatchingSupplier() {
		Supplier supplier = new Supplier();
		supplier.setName("Commission Search Supplier");
		supplier = supplierRepo.save(supplier);

		CommissionPurchase purchase = new CommissionPurchase();
		purchase.setSupplier(supplier);
		purchase.setSupplierpayableAmount(new BigDecimal("125.00"));
		purchase = commissionPurchaseRepo.save(purchase);

		SupplierCommissionPayment payment = new SupplierCommissionPayment();
		payment.setSupplier(supplier);
		payment.setPaymentAmount(new BigDecimal("25.00"));
		payment.setPaymentMethod("Cash");
		payment.setPaymentDateTime(java.time.LocalDate.now());
		payment = supplierCommissionPaymentRepo.save(payment);

		try {
			List<com.fresh.veggies.DTO.supplierCommissionMoneyCalcu> results =
					supplierRepo.searchCommissionpayment("commission search");

			assertEquals(1, results.size());
			assertEquals(new BigDecimal("125.00"), results.get(0).getTotalSupplierPayableAmount());
			assertEquals(new BigDecimal("25.00"), results.get(0).getTotalAmountPaidByme());
			assertEquals(new BigDecimal("100.00"), results.get(0).getDueAmount());
		} finally {
			supplierCommissionPaymentRepo.delete(payment);
			commissionPurchaseRepo.delete(purchase);
			supplierRepo.delete(supplier);
		}
	}

	@Test
	void issuedCrateOptionsReturnUniqueCrateNamesAndPricesForCustomer() {
		Customer customer = new Customer();
		customer.setName("Crate options customer");
		customer = customerRepo.save(customer);

		Customer otherCustomer = new Customer();
		otherCustomer.setName("Other crate options customer");
		otherCustomer = customerRepo.save(otherCustomer);

		List<CrateEntry> entries = crateEntryRepo.saveAll(List.of(
				crateEntry(customer, "NCM", "50.00"),
				crateEntry(customer, "NCM", "50.00"),
				crateEntry(customer, "NCM", "60.00"),
				crateEntry(customer, "BIG", "70.00"),
				crateEntry(otherCustomer, "OTHER", "80.00")));

		try {
			var options = crateEntryRepo.findIssuedCrateOptionsByCustomerId(customer.getId());

			assertEquals(3, options.size());
			assertEquals("BIG", options.get(0).getCrateName());
			assertEquals(0, new BigDecimal("70.00").compareTo(options.get(0).getUnitPrice()));
			assertEquals("NCM", options.get(1).getCrateName());
			assertEquals(0, new BigDecimal("50.00").compareTo(options.get(1).getUnitPrice()));
			assertEquals("NCM", options.get(2).getCrateName());
			assertEquals(0, new BigDecimal("60.00").compareTo(options.get(2).getUnitPrice()));
		} finally {
			crateEntryRepo.deleteAll(entries);
			customerRepo.delete(otherCustomer);
			customerRepo.delete(customer);
		}
	}

	private CrateEntry crateEntry(Customer customer, String crateName, String unitPrice) {
		CrateEntry entry = new CrateEntry();
		entry.setCustomer(customer);
		entry.setQuantity(BigDecimal.ONE);
		entry.setEntryDate(java.time.LocalDate.now());

		CrateDetails details = new CrateDetails();
		details.setCrateEntry(entry);
		details.setCratename(crateName);
		details.setQuantity(BigDecimal.ONE);
		details.setUnitprice(new BigDecimal(unitPrice));
		entry.getCratedetails().add(details);
		return entry;
	}
}
