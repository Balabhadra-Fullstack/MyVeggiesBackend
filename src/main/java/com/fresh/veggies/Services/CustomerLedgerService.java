package com.fresh.veggies.Services;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.Entity.CrateDetails;
import com.fresh.veggies.Entity.CrateEntry;
import com.fresh.veggies.Entity.CrateReturnDetails;
import com.fresh.veggies.Entity.CrateReturnEntry;
import com.fresh.veggies.Entity.Customer;
import com.fresh.veggies.Entity.CustomerPayment;
import com.fresh.veggies.Entity.Sale;
import com.fresh.veggies.Entity.SaleItems;
import com.fresh.veggies.Exception.CustomerNotFoundException;
import com.fresh.veggies.Repository.CrateEntryRepo;
import com.fresh.veggies.Repository.CrateReturnEntryRepo;
import com.fresh.veggies.Repository.CustomerPaymentRepo;
import com.fresh.veggies.Repository.CustomerRepo;
import com.fresh.veggies.Repository.SaleRepo;

@Service
public class CustomerLedgerService {

    private static final BigDecimal ZERO = BigDecimal.ZERO;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final float TABLE_LEFT = 28;
    private static final float TABLE_RIGHT = 567;
    private static final float TABLE_TOP = 670;
    private static final float HEADER_ROW_HEIGHT = 22;
    private static final float DATA_ROW_HEIGHT = 17;
    private static final float SUMMARY_ROW_HEIGHT = 20;
    private static final int MAX_ROWS_PER_PAGE = 28;
    private static final float[] COLUMN_X = {28, 94, 157, 377, 440, 503, 567};

    private final SaleRepo saleRepository;
    private final CrateEntryRepo crateEntryRepository;
    private final CrateReturnEntryRepo crateReturnEntryRepository;
    private final CustomerPaymentRepo paymentRepository;
    private final CustomerRepo customerRepository;

    public CustomerLedgerService(
            SaleRepo saleRepository,
            CrateEntryRepo crateEntryRepository,
            CrateReturnEntryRepo crateReturnEntryRepository,
            CustomerPaymentRepo paymentRepository,
            CustomerRepo customerRepository) {
        this.saleRepository = saleRepository;
        this.crateEntryRepository = crateEntryRepository;
        this.crateReturnEntryRepository = crateReturnEntryRepository;
        this.paymentRepository = paymentRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateCustomerLedgerPdf(Long customerId, LocalDate startDate, LocalDate endDate) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with id: " + customerId));

        BigDecimal openingBalance = startDate == null
                ? ZERO
                : balanceBefore(customerId, startDate);
        List<LedgerItem> entries = loadEntries(customerId, startDate, endDate);
        entries.sort(Comparator.comparing(LedgerItem::date)
                .thenComparingInt(item -> item.order())
                .thenComparing(LedgerItem::id));

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            writePdf(document, customer, startDate, endDate, openingBalance, entries);
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate customer ledger PDF", e);
        }
    }

    @Transactional(readOnly = true)
    public byte[] generateCustomerCrateLedgerPdf(Long customerId, LocalDate startDate, LocalDate endDate) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new CustomerNotFoundException(
                        "Customer not found with id: " + customerId));

        List<CrateLedgerEvent> openingEntries = startDate == null
                ? List.of()
                : loadCrateEvents(
                        crateEntryRepository.findByCustomerIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
                                customerId, startDate),
                        crateReturnEntryRepository
                                .findByCustomerIdAndReturnDateBeforeOrderByReturnDateAscIdAsc(
                                        customerId, startDate));
        List<CrateLedgerEvent> entries;
        if (startDate == null) {
            entries = loadCrateEvents(
                    crateEntryRepository.findByCustomerIdOrderByEntryDateAscIdAsc(customerId),
                    crateReturnEntryRepository.findByCustomerIdOrderByReturnDateAscIdAsc(customerId));
        } else {
            entries = loadCrateEvents(
                    crateEntryRepository.findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                            customerId, startDate, endDate),
                    crateReturnEntryRepository
                            .findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
                                    customerId, startDate, endDate));
        }
        entries.sort(Comparator.comparing(CrateLedgerEvent::date)
                .thenComparingInt(CrateLedgerEvent::order)
                .thenComparing(CrateLedgerEvent::id));

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            writeCrateLedgerPdf(document, customer, startDate, endDate, openingEntries, entries);
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate customer crate ledger PDF", e);
        }
    }

    private List<CrateLedgerEvent> loadCrateEvents(
            List<CrateEntry> crateEntries, List<CrateReturnEntry> crateReturns) {
        List<CrateLedgerEvent> events = new ArrayList<>(crateEntries.size() + crateReturns.size());
        for (CrateEntry entry : crateEntries) {
            events.add(new CrateLedgerEvent(
                    entry.getEntryDate(), entry.getId(), "Entry", 0, true,
                    crateEntryLines(entry)));
        }
        for (CrateReturnEntry entry : crateReturns) {
            events.add(new CrateLedgerEvent(
                    entry.getReturnDate(), entry.getId(), "Return", 1, false,
                    crateReturnLines(entry)));
        }
        return events;
    }

    private List<CrateLedgerLine> crateEntryLines(CrateEntry entry) {
        if (entry.getCratedetails() != null && !entry.getCratedetails().isEmpty()) {
            return entry.getCratedetails().stream()
                    .map(line -> new CrateLedgerLine(
                            textOrDefault(line.getCratename(), "Crate"),
                            amountOrZero(line.getQuantity()),
                            amountOrZero(line.getUnitprice()),
                            crateDetailAmount(line)))
                    .toList();
        }
        BigDecimal quantity = amountOrZero(entry.getQuantity());
        BigDecimal amount = amountOrZero(entry.getTotalAmount());
        return List.of(new CrateLedgerLine(
                "Crate", quantity, impliedUnitPrice(amount, quantity), amount));
    }

    private List<CrateLedgerLine> crateReturnLines(CrateReturnEntry entry) {
        if (entry.getCratereturndetails() != null && !entry.getCratereturndetails().isEmpty()) {
            return entry.getCratereturndetails().stream()
                    .map(line -> new CrateLedgerLine(
                            textOrDefault(line.getCratename(), "Crate"),
                            amountOrZero(line.getQuantity()),
                            amountOrZero(line.getUnitamount()),
                            crateReturnDetailAmount(line)))
                    .toList();
        }
        BigDecimal quantity = amountOrZero(entry.getQuantity());
        BigDecimal amount = amountOrZero(entry.getReturnTotal());
        return List.of(new CrateLedgerLine(
                "Crate", quantity, impliedUnitPrice(amount, quantity), amount));
    }

    private BigDecimal impliedUnitPrice(BigDecimal amount, BigDecimal quantity) {
        return quantity.signum() == 0
                ? ZERO
                : amount.divide(quantity, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal crateReturnDetailAmount(CrateReturnDetails line) {
        if (line.getTotalAmount() != null) {
            return line.getTotalAmount();
        }
        return amountOrZero(line.getQuantity()).multiply(amountOrZero(line.getUnitamount()));
    }

    private void writeCrateLedgerPdf(
            PDDocument document,
            Customer customer,
            LocalDate startDate,
            LocalDate endDate,
            List<CrateLedgerEvent> openingEntries,
            List<CrateLedgerEvent> entries) throws IOException {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        Map<String, BigDecimal> balances = new TreeMap<>();
        Map<String, BigDecimal> quantities = new TreeMap<>();
        applyCrateEvents(balances, quantities, openingEntries);
        List<LedgerRow> rows = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> opening : balances.entrySet()) {
            BigDecimal openingQuantity = quantities.getOrDefault(opening.getKey(), ZERO);
            CrateLedgerLine openingLine = new CrateLedgerLine(
                    opening.getKey(),
                    openingQuantity,
                    impliedUnitPrice(opening.getValue(), openingQuantity),
                    opening.getValue());
            List<String> descriptionLines = wrapText(
                    regular, crateLineDescription(openingLine), 8, COLUMN_X[3] - COLUMN_X[2] - 8);
            rows.add(new LedgerRow(
                    "", "Opening", descriptionLines.get(0), "", "", money(opening.getValue()), false));
            for (int i = 1; i < descriptionLines.size(); i++) {
                rows.add(LedgerRow.detail(descriptionLines.get(i)));
            }
        }
        if (rows.isEmpty()) {
            rows.add(new LedgerRow("", "Opening", "Opening Balance", "", "", money(ZERO), false));
        }

        BigDecimal issuedTotal = ZERO;
        BigDecimal returnedTotal = ZERO;
        for (CrateLedgerEvent entry : entries) {
            for (CrateLedgerLine line : entry.lines()) {
                BigDecimal balance = balances.getOrDefault(line.crateName(), ZERO);
                balance = entry.issued() ? balance.add(line.amount()) : balance.subtract(line.amount());
                balances.put(line.crateName(), balance);
                BigDecimal crateQuantity = quantities.getOrDefault(line.crateName(), ZERO);
                quantities.put(line.crateName(), entry.issued()
                        ? crateQuantity.add(line.quantity())
                        : crateQuantity.subtract(line.quantity()));
                List<String> descriptionLines = wrapText(
                        regular, crateLineDescription(line), 8, COLUMN_X[3] - COLUMN_X[2] - 8);
                rows.add(new LedgerRow(
                        entry.date().format(DATE_FORMAT),
                        entry.type(),
                        descriptionLines.get(0),
                        entry.issued() ? money(line.amount()) : "",
                        entry.issued() ? "" : money(line.amount()),
                        money(balance),
                        false));
                for (int i = 1; i < descriptionLines.size(); i++) {
                    rows.add(LedgerRow.detail(descriptionLines.get(i)));
                }
                if (entry.issued()) {
                    issuedTotal = issuedTotal.add(line.amount());
                } else {
                    returnedTotal = returnedTotal.add(line.amount());
                }
            }
        }
        BigDecimal closingBalance = balances.values().stream().reduce(ZERO, BigDecimal::add);
        List<List<LedgerRow>> pages = paginate(rows);
        LocalDate periodStart = startDate == null
                ? entries.stream().map(CrateLedgerEvent::date).min(LocalDate::compareTo).orElse(null)
                : startDate;
        LocalDate periodEnd = endDate == null ? LocalDate.now() : endDate;

        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                drawLetterhead(content, bold, regular, customer, periodStart, periodEnd);
                float tableBottom = drawTableHeader(
                        content, bold,
                        new String[] {"DATE", "TYPE", "CRATE", "ISSUED RS", "RETURN RS", "BALANCE"});
                for (LedgerRow row : pages.get(pageIndex)) {
                    tableBottom = drawRow(content, regular, bold, row, tableBottom, DATA_ROW_HEIGHT);
                }
                if (pageIndex == pages.size() - 1) {
                    LedgerRow totalRow = new LedgerRow(
                            "", "", "TOTAL", money(issuedTotal), money(returnedTotal), "", true);
                    tableBottom = drawRow(content, regular, bold, totalRow, tableBottom, SUMMARY_ROW_HEIGHT);
                    LedgerRow closingRow = new LedgerRow(
                            "", "", "CLOSING BALANCE", "", "", money(closingBalance), true);
                    tableBottom = drawRow(content, regular, bold, closingRow, tableBottom, SUMMARY_ROW_HEIGHT);
                }
                drawVerticalBorders(content, tableBottom);
                drawCenteredText(content, regular, 8, 297.5f, 27,
                        "Page " + (pageIndex + 1) + " of " + pages.size(), 90, 90, 90);
            }
        }
    }

    private String crateLineDescription(CrateLedgerLine line) {
        return line.crateName() + " (" + quantity(line.quantity())
                + " @ " + money(line.unitPrice())
                + " = " + money(line.amount()) + ")";
    }

    private void applyCrateEvents(
            Map<String, BigDecimal> balances,
            Map<String, BigDecimal> quantities,
            List<CrateLedgerEvent> events) {
        for (CrateLedgerEvent event : events) {
            for (CrateLedgerLine line : event.lines()) {
                BigDecimal balance = balances.getOrDefault(line.crateName(), ZERO);
                balances.put(line.crateName(), event.issued()
                        ? balance.add(line.amount())
                        : balance.subtract(line.amount()));
                BigDecimal crateQuantity = quantities.getOrDefault(line.crateName(), ZERO);
                quantities.put(line.crateName(), event.issued()
                        ? crateQuantity.add(line.quantity())
                        : crateQuantity.subtract(line.quantity()));
            }
        }
    }

    private BigDecimal balanceBefore(Long customerId, LocalDate startDate) {
        BigDecimal sales = sumSales(
                saleRepository.findByCustomerIdAndSaleDateBeforeOrderBySaleDateAscIdAsc(customerId, startDate));
        BigDecimal crateCharges = sumCrateEntries(
                crateEntryRepository.findByCustomerIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(
                        customerId, startDate));
        BigDecimal crateReturns = sumCrateReturns(
                crateReturnEntryRepository
                        .findByCustomerIdAndReturnDateBeforeOrderByReturnDateAscIdAsc(
                                customerId, startDate));
        BigDecimal payments = sumPayments(
                paymentRepository.findByCustomerIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                        customerId, startDate));
        return sales.add(crateCharges).subtract(crateReturns).subtract(payments);
    }

    private List<LedgerItem> loadEntries(Long customerId, LocalDate startDate, LocalDate endDate) {
        List<Sale> sales;
        List<CrateEntry> crateEntries;
        List<CrateReturnEntry> crateReturns;
        List<CustomerPayment> payments;
        if (startDate == null) {
            sales = saleRepository.findByCustomerIdOrderBySaleDateAscIdAsc(customerId);
            crateEntries = crateEntryRepository.findByCustomerIdOrderByEntryDateAscIdAsc(customerId);
            crateReturns = crateReturnEntryRepository
                    .findByCustomerIdOrderByReturnDateAscIdAsc(customerId);
            payments = paymentRepository.findByCustomerIdOrderByPaymentDateTimeAscIdAsc(customerId);
        } else {
            sales = saleRepository.findByCustomerIdAndSaleDateBetweenOrderBySaleDateAscIdAsc(
                    customerId, startDate, endDate);
            crateEntries = crateEntryRepository.findByCustomerIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                    customerId, startDate, endDate);
            crateReturns = crateReturnEntryRepository
                    .findByCustomerIdAndReturnDateBetweenOrderByReturnDateAscIdAsc(
                            customerId, startDate, endDate);
            payments = paymentRepository
                    .findByCustomerIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                            customerId, startDate, endDate);
        }

        List<LedgerItem> entries = new ArrayList<>(
                sales.size() + crateEntries.size() + crateReturns.size() + payments.size());
        for (Sale sale : sales) {
            List<String> details = sale.getItems().stream()
                    .map(this::saleItemDescription)
                    .toList();
            entries.add(new LedgerItem(
                    sale.getSaleDate(), sale.getId(), "Sale", 0, true,
                    details, amountOrZero(sale.getTotalsaleamount())));
        }
        for (CrateEntry entry : crateEntries) {
            List<String> details = new ArrayList<>();
            details.add("Quantity: " + quantity(entry.getQuantity()));
            for (CrateDetails line : entry.getCratedetails()) {
                details.add(crateItemDescription(line));
            }
            entries.add(new LedgerItem(
                    entry.getEntryDate(), entry.getId(), "Crate", 1, true,
                    details, crateEntryAmount(entry)));
        }
        for (CrateReturnEntry entry : crateReturns) {
            List<String> details = new ArrayList<>();
            details.add("Quantity: " + quantity(entry.getQuantity()));
            if (entry.getCratereturndetails() != null) {
                for (CrateReturnDetails line : entry.getCratereturndetails()) {
                    details.add(crateReturnItemDescription(line));
                }
            }
            entries.add(new LedgerItem(
                    entry.getReturnDate(), entry.getId(), "Crate Return", 2, false,
                    details, crateReturnAmount(entry)));
        }
        for (CustomerPayment payment : payments) {
            entries.add(new LedgerItem(
                    payment.getPaymentDateTime(), payment.getId(), "Payment", 3, false,
                    List.of("Method: " + textOrDefault(payment.getPaymentMethod(), "")),
                    amountOrZero(payment.getPaymentAmount())));
        }
        return entries;
    }

    private String saleItemDescription(SaleItems item) {
        String vegetableName = item.getVegitable() == null || item.getVegitable().getName() == null
                ? "Item"
                : item.getVegitable().getName();
        String unit = textOrDefault(item.getUnits(), "kg");
        return vegetableName + " (" + quantity(item.getPocket()) + " pockets, "
                + quantity(item.getKg()) + " " + unit
                + " @ " + money(amountOrZero(item.getPrice())) + "/" + unit
                + " = " + money(amountOrZero(item.getTotalunitprice())) + ")";
    }

    private String crateItemDescription(CrateDetails line) {
        String name = line.getCratename() == null ? "Crate" : line.getCratename();
        return name + " (" + quantity(line.getQuantity())
                + " @ " + money(amountOrZero(line.getUnitprice()))
                + " = " + money(crateDetailAmount(line)) + ")";
    }

    private String crateReturnItemDescription(CrateReturnDetails line) {
        String name = line.getCratename() == null ? "Crate" : line.getCratename();
        return name + " (" + quantity(line.getQuantity())
                + " @ " + money(amountOrZero(line.getUnitamount()))
                + " = " + money(crateReturnDetailAmount(line)) + ")";
    }

    private BigDecimal crateEntryAmount(CrateEntry entry) {
        if (entry.getCratedetails() != null && !entry.getCratedetails().isEmpty()) {
            return entry.getCratedetails().stream()
                    .map(this::crateDetailAmount)
                    .reduce(ZERO, BigDecimal::add);
        }
        return amountOrZero(entry.getTotalAmount());
    }

    private BigDecimal crateDetailAmount(CrateDetails line) {
        if (line.getTotalAmount() != null) {
            return line.getTotalAmount();
        }
        return amountOrZero(line.getQuantity()).multiply(amountOrZero(line.getUnitprice()));
    }

    private BigDecimal crateReturnAmount(CrateReturnEntry entry) {
        if (entry.getCratereturndetails() != null && !entry.getCratereturndetails().isEmpty()) {
            return entry.getCratereturndetails().stream()
                    .map(this::crateReturnDetailAmount)
                    .reduce(ZERO, BigDecimal::add);
        }
        return amountOrZero(entry.getReturnTotal());
    }

    private BigDecimal sumSales(List<Sale> sales) {
        return sales.stream().map(sale -> amountOrZero(sale.getTotalsaleamount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal sumCrateEntries(List<CrateEntry> entries) {
        return entries.stream().map(this::crateEntryAmount).reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal sumCrateReturns(List<CrateReturnEntry> entries) {
        return entries.stream().map(this::crateReturnAmount).reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal sumPayments(List<CustomerPayment> payments) {
        return payments.stream().map(payment -> amountOrZero(payment.getPaymentAmount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal amountOrZero(BigDecimal amount) {
        return amount == null ? ZERO : amount;
    }

    private String quantity(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private String textOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private void writePdf(
            PDDocument document,
            Customer customer,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal openingBalance,
            List<LedgerItem> entries) throws IOException {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        List<LedgerRow> rows = ledgerRows(entries, openingBalance, regular);
        List<List<LedgerRow>> pages = paginate(rows);
        BigDecimal debitTotal = entries.stream()
                .filter(LedgerItem::increasesBalance)
                .map(LedgerItem::amount)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal creditTotal = entries.stream()
                .filter(entry -> !entry.increasesBalance())
                .map(LedgerItem::amount)
                .reduce(ZERO, BigDecimal::add);
        LocalDate periodStart = startDate == null
                ? entries.stream().map(LedgerItem::date).min(LocalDate::compareTo).orElse(null)
                : startDate;
        LocalDate periodEnd = endDate == null ? LocalDate.now() : endDate;

        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                drawLetterhead(content, bold, regular, customer, periodStart, periodEnd);
                float tableBottom = drawTableHeader(content, bold);
                if (pageIndex == 0) {
                    LedgerRow openingRow = new LedgerRow(
                            "", "", "Opening Balance", "", "", balanceText(openingBalance), false);
                    tableBottom = drawRow(content, regular, bold, openingRow, tableBottom, DATA_ROW_HEIGHT);
                    drawHorizontalLine(content, tableBottom);
                }

                for (LedgerRow row : pages.get(pageIndex)) {
                    tableBottom = drawRow(content, regular, bold, row, tableBottom, DATA_ROW_HEIGHT);
                }

                if (pageIndex == pages.size() - 1) {
                    LedgerRow totalRow = new LedgerRow(
                            "", "", "TOTAL", money(debitTotal), money(creditTotal), "", true);
                    tableBottom = drawRow(content, regular, bold, totalRow, tableBottom, SUMMARY_ROW_HEIGHT);
                    LedgerRow closingRow = new LedgerRow(
                            "", "", "CLOSING BALANCE", "", "",
                            balanceText(closingBalance(entries, openingBalance)), true);
                    tableBottom = drawRow(content, regular, bold, closingRow, tableBottom, SUMMARY_ROW_HEIGHT);
                }

                drawVerticalBorders(content, tableBottom);
                drawCenteredText(content, regular, 8, 297.5f, 27,
                        "Page " + (pageIndex + 1) + " of " + pages.size(), 90, 90, 90);
            }
        }
    }

    private List<LedgerRow> ledgerRows(
            List<LedgerItem> entries, BigDecimal openingBalance, PDType1Font font) throws IOException {
        List<LedgerRow> rows = new ArrayList<>();
        BigDecimal balance = openingBalance;
        for (LedgerItem entry : entries) {
            balance = entry.increasesBalance()
                    ? balance.add(entry.amount())
                    : balance.subtract(entry.amount());

            List<String> details = new ArrayList<>(entry.details());
            String firstDetail = details.isEmpty() ? "" : details.remove(0);
            List<String> firstLines = wrapText(font, firstDetail, 8, COLUMN_X[3] - COLUMN_X[2] - 8);
            rows.add(new LedgerRow(
                    entry.date().format(DATE_FORMAT),
                    entry.type(),
                    firstLines.get(0),
                    entry.increasesBalance() ? money(entry.amount()) : "",
                    entry.increasesBalance() ? "" : money(entry.amount()),
                    balanceText(balance),
                    false));
            for (int i = 1; i < firstLines.size(); i++) {
                rows.add(LedgerRow.detail(firstLines.get(i)));
            }
            for (String detail : details) {
                for (String line : wrapText(font, detail, 8, COLUMN_X[3] - COLUMN_X[2] - 8)) {
                    rows.add(LedgerRow.detail(line));
                }
            }
        }
        return rows;
    }

    private List<List<LedgerRow>> paginate(List<LedgerRow> rows) {
        List<List<LedgerRow>> pages = new ArrayList<>();
        for (int start = 0; start < rows.size(); start += MAX_ROWS_PER_PAGE) {
            pages.add(rows.subList(start, Math.min(start + MAX_ROWS_PER_PAGE, rows.size())));
        }
        if (pages.isEmpty()) {
            pages.add(List.of());
        }
        return pages;
    }

    private void drawLetterhead(
            PDPageContentStream content,
            PDType1Font bold,
            PDType1Font regular,
            Customer customer,
            LocalDate periodStart,
            LocalDate periodEnd) throws IOException {
        drawCenteredText(content, bold, 20, 297.5f, 756, "NCM", 24, 38, 122);
        drawCenteredText(content, regular, 9, 297.5f, 739,
                "New vegetable market, Purushottampur, Ganjam, Odisha", 42, 42, 42);
        drawCenteredText(content, regular, 9, 297.5f, 724,
                "Mob. No. 6372550991/8328940374 9937553645", 42, 42, 42);

        String from = periodStart == null ? "-" : periodStart.format(DATE_FORMAT);
        String to = periodEnd.format(DATE_FORMAT);
        String account = "(Account of " + pdfSafe(customer.getName()) + " :)"
                + "     From " + from + " To " + to;
        drawCenteredText(content, bold, 10, 297.5f, 695, account, 112, 38, 38);
    }

    private float drawTableHeader(PDPageContentStream content, PDType1Font bold) throws IOException {
        return drawTableHeader(content, bold, new String[] {"DATE", "TYPE", "DETAILS", "DEBIT", "CREDIT", "BALANCE"});
    }

    private float drawTableHeader(
            PDPageContentStream content, PDType1Font bold, String[] headers) throws IOException {
        float bottom = TABLE_TOP - HEADER_ROW_HEIGHT;
        drawHorizontalLine(content, TABLE_TOP);
        for (int i = 0; i < headers.length; i++) {
            drawCellText(content, bold, 9, i, TABLE_TOP - 15, headers[i], true, 128, 0, 112);
        }
        drawHorizontalLine(content, bottom);
        return bottom;
    }

    private float drawRow(
            PDPageContentStream content,
            PDType1Font regular,
            PDType1Font bold,
            LedgerRow row,
            float top,
            float height) throws IOException {
        PDType1Font font = row.bold() ? bold : regular;
        float baseline = top - height + 5.5f;
        String[] values = {
                row.date(), row.type(), row.details(),
                row.debit(), row.credit(), row.balance()
        };
        for (int i = 0; i < values.length; i++) {
            drawCellText(content, font, 8, i, baseline, values[i], i >= 3, 35, 35, 35);
        }
        float bottom = top - height;
        drawHorizontalLine(content, bottom);
        return bottom;
    }

    private void drawCellText(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            int column,
            float y,
            String text,
            boolean rightAlign,
            int red,
            int green,
            int blue) throws IOException {
        String safe = pdfSafe(text);
        float x = COLUMN_X[column] + 4;
        if (rightAlign && !safe.isEmpty()) {
            float textWidth = font.getStringWidth(safe) / 1000 * fontSize;
            x = COLUMN_X[column + 1] - textWidth - 4;
        }
        drawText(content, font, fontSize, x, y, safe, red, green, blue);
    }

    private void drawVerticalBorders(PDPageContentStream content, float bottom) throws IOException {
        content.setStrokingColor(20 / 255f, 20 / 255f, 20 / 255f);
        content.setLineWidth(0.7f);
        for (float x : COLUMN_X) {
            content.moveTo(x, TABLE_TOP);
            content.lineTo(x, bottom);
        }
        content.stroke();
    }

    private void drawHorizontalLine(PDPageContentStream content, float y) throws IOException {
        content.setStrokingColor(20 / 255f, 20 / 255f, 20 / 255f);
        content.setLineWidth(0.7f);
        content.moveTo(TABLE_LEFT, y);
        content.lineTo(TABLE_RIGHT, y);
        content.stroke();
    }

    private void drawCenteredText(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            float centerX,
            float y,
            String text,
            int red,
            int green,
            int blue) throws IOException {
        String safe = pdfSafe(text);
        float width = font.getStringWidth(safe) / 1000 * fontSize;
        drawText(content, font, fontSize, centerX - width / 2, y, safe, red, green, blue);
    }

    private void drawText(
            PDPageContentStream content,
            PDType1Font font,
            float fontSize,
            float x,
            float y,
            String text,
            int red,
            int green,
            int blue) throws IOException {
        content.beginText();
        content.setNonStrokingColor(red / 255f, green / 255f, blue / 255f);
        content.setFont(font, fontSize);
        content.newLineAtOffset(x, y);
        content.showText(text);
        content.endText();
    }

    private List<String> wrapText(PDType1Font font, String text, float fontSize, float maxWidth)
            throws IOException {
        String safe = pdfSafe(text);
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : safe.split("\\s+")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (font.getStringWidth(candidate) / 1000 * fontSize <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
            } else {
                if (line.length() > 0) {
                    lines.add(line.toString());
                }
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines.isEmpty() ? List.of("") : lines;
    }

    private String pdfSafe(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder safe = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            safe.append(character >= 32 && character <= 126 ? character : '?');
        }
        return safe.toString();
    }

    private String money(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
        return format.format(amount);
    }

    private String balanceText(BigDecimal balance) {
        return money(balance.abs()) + (balance.signum() < 0 ? " Cr." : " Dr.");
    }

    private BigDecimal closingBalance(List<LedgerItem> entries, BigDecimal openingBalance) {
        return entries.stream()
                .map(entry -> entry.increasesBalance() ? entry.amount() : entry.amount().negate())
                .reduce(openingBalance, BigDecimal::add);
    }

    private record LedgerItem(
            LocalDate date,
            Long id,
            String type,
            int order,
            boolean increasesBalance,
            List<String> details,
            BigDecimal amount) {
    }

    private record CrateLedgerEvent(
            LocalDate date,
            Long id,
            String type,
            int order,
            boolean issued,
            List<CrateLedgerLine> lines) {
    }

    private record CrateLedgerLine(
            String crateName, BigDecimal quantity, BigDecimal unitPrice, BigDecimal amount) {
    }

    private record LedgerRow(
            String date,
            String type,
            String details,
            String debit,
            String credit,
            String balance,
            boolean bold) {
        private static LedgerRow detail(String details) {
            return new LedgerRow("", "", details, "", "", "", false);
        }
    }
}
