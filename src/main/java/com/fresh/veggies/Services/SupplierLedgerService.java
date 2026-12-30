package com.fresh.veggies.Services;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fresh.veggies.Entity.Purchase;
import com.fresh.veggies.Entity.PurchaseItems;
import com.fresh.veggies.Entity.CommissionPurchase;
import com.fresh.veggies.Entity.CommissionPurchaseItems;
import com.fresh.veggies.Entity.Supplier;
import com.fresh.veggies.Entity.SupplierCommissionPayment;
import com.fresh.veggies.Entity.SupplierPayment;
import com.fresh.veggies.Exception.SupplierNotFoundException;
import com.fresh.veggies.Repository.CommissionPurchaseRepo;
import com.fresh.veggies.Repository.PurchaseRepo;
import com.fresh.veggies.Repository.SupplierCommissionPaymentRepo;
import com.fresh.veggies.Repository.SupplierPaymentRepo;
import com.fresh.veggies.Repository.SupplierRepo;

@Service
public class SupplierLedgerService {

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

    private final PurchaseRepo purchaseRepository;
    private final SupplierPaymentRepo paymentRepository;
    private final CommissionPurchaseRepo commissionPurchaseRepository;
    private final SupplierCommissionPaymentRepo commissionPaymentRepository;
    private final SupplierRepo supplierRepository;

    public SupplierLedgerService(
            PurchaseRepo purchaseRepository,
            SupplierPaymentRepo paymentRepository,
            CommissionPurchaseRepo commissionPurchaseRepository,
            SupplierCommissionPaymentRepo commissionPaymentRepository,
            SupplierRepo supplierRepository) {
        this.purchaseRepository = purchaseRepository;
        this.paymentRepository = paymentRepository;
        this.commissionPurchaseRepository = commissionPurchaseRepository;
        this.commissionPaymentRepository = commissionPaymentRepository;
        this.supplierRepository = supplierRepository;
    }

    @Transactional(readOnly = true)
    public byte[] generateSupplierLedgerPdf(Long supplierId, LocalDate startDate, LocalDate endDate) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new SupplierNotFoundException("Supplier not found with id: " + supplierId));

        BigDecimal openingBalance = startDate == null
                ? ZERO
                : totalPurchases(purchaseRepository
                        .findBySupplierIdAndEntryDateBeforeOrderByEntryDateAscIdAsc(supplierId, startDate))
                        .subtract(totalPayments(paymentRepository
                                .findBySupplierIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                                        supplierId, startDate)));

        List<LedgerItem> entries = loadSupplierEntries(supplierId, startDate, endDate);
        return createLedgerPdf(supplier, startDate, endDate, openingBalance, entries);
    }

    @Transactional(readOnly = true)
    public byte[] generateSupplierCommissionLedgerPdf(
            Long supplierId, LocalDate startDate, LocalDate endDate) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new SupplierNotFoundException("Supplier not found with id: " + supplierId));

        BigDecimal openingBalance = startDate == null
                ? ZERO
                : totalCommissionPurchases(commissionPurchaseRepository
                        .findBySupplierIdAndPurchaseDateBeforeOrderByPurchaseDateAscIdAsc(supplierId, startDate))
                        .subtract(totalCommissionPayments(commissionPaymentRepository
                                .findBySupplierIdAndPaymentDateTimeBeforeOrderByPaymentDateTimeAscIdAsc(
                                        supplierId, startDate)));

        List<LedgerItem> entries = loadCommissionEntries(supplierId, startDate, endDate);
        return createLedgerPdf(supplier, startDate, endDate, openingBalance, entries);
    }

    private byte[] createLedgerPdf(
            Supplier supplier,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal openingBalance,
            List<LedgerItem> entries) {
        entries.sort(Comparator.comparing(LedgerItem::date)
                .thenComparing(item -> item.increasesBalance() ? 0 : 1)
                .thenComparing(LedgerItem::type)
                .thenComparing(LedgerItem::id));

        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            writePdf(document, supplier, startDate, endDate, openingBalance, entries);
            document.save(output);
            return output.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("Unable to generate supplier ledger PDF", e);
        }
    }

    private List<LedgerItem> loadSupplierEntries(Long supplierId, LocalDate startDate, LocalDate endDate) {
        List<Purchase> purchases;
        List<SupplierPayment> payments;
        if (startDate == null) {
            purchases = purchaseRepository.findBySupplierIdOrderByEntryDateAscIdAsc(supplierId);
            payments = paymentRepository.findBySupplierIdOrderByPaymentDateTimeAscIdAsc(supplierId);
        } else {
            purchases = purchaseRepository.findBySupplierIdAndEntryDateBetweenOrderByEntryDateAscIdAsc(
                    supplierId, startDate, endDate);
            payments = paymentRepository.findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                    supplierId, startDate, endDate);
        }

        List<LedgerItem> entries = new ArrayList<>(purchases.size() + payments.size());
        for (Purchase purchase : purchases) {
            List<String> details = new ArrayList<>();
            if (purchase.getVehiclename() != null && !purchase.getVehiclename().isBlank()) {
                details.add("Vehicle: " + purchase.getVehiclename());
            }
            for (PurchaseItems item : purchase.getPurchaseItems()) {
                details.add(purchaseItemDescription(item));
            }
            entries.add(new LedgerItem(
                    purchase.getEntryDate(), purchase.getId(), "Purchase", true,
                    details, amountOrZero(purchase.getNetAmount())));
        }
        for (SupplierPayment payment : payments) {
            entries.add(new LedgerItem(
                    payment.getPaymentDateTime(), payment.getId(), "Payment", false,
                    List.of("Method: " + payment.getPaymentMethod()),
                    amountOrZero(payment.getPaymentAmount())));
        }
        return entries;
    }

    private List<LedgerItem> loadCommissionEntries(
            Long supplierId, LocalDate startDate, LocalDate endDate) {
        List<CommissionPurchase> commissionPurchases;
        List<SupplierCommissionPayment> commissionPayments;
        if (startDate == null) {
            commissionPurchases = commissionPurchaseRepository
                    .findBySupplierIdOrderByPurchaseDateAscIdAsc(supplierId);
            commissionPayments = commissionPaymentRepository
                    .findBySupplierIdOrderByPaymentDateTimeAscIdAsc(supplierId);
        } else {
            commissionPurchases = commissionPurchaseRepository
                    .findBySupplierIdAndPurchaseDateBetweenOrderByPurchaseDateAscIdAsc(
                            supplierId, startDate, endDate);
            commissionPayments = commissionPaymentRepository
                    .findBySupplierIdAndPaymentDateTimeBetweenOrderByPaymentDateTimeAscIdAsc(
                            supplierId, startDate, endDate);
        }

        List<LedgerItem> entries = new ArrayList<>(commissionPurchases.size() + commissionPayments.size());
        for (CommissionPurchase purchase : commissionPurchases) {
            List<String> details = new ArrayList<>();
            if (purchase.getTruckNumber() != null && !purchase.getTruckNumber().isBlank()) {
                details.add("Truck: " + purchase.getTruckNumber());
            }
            details.add("Vegetables: " + money(amountOrZero(purchase.getTotalVegetableAmount()))
                    + ", Commission: " + money(commissionAmount(purchase))
                    + ", Truck charges: " + money(amountOrZero(purchase.getTruckCharges()))
                    + ", Labor charges: " + money(amountOrZero(purchase.getLaborCharges()))
                    + ", Other charges: " + money(amountOrZero(purchase.getOtherCharges())));
            for (CommissionPurchaseItems item : purchase.getItems()) {
                details.add(commissionPurchaseItemDescription(item));
            }
            entries.add(new LedgerItem(
                    purchase.getPurchaseDate(), purchase.getId(), "Commission", true,
                    details, amountOrZero(purchase.getSupplierpayableAmount())));
        }
        for (SupplierCommissionPayment payment : commissionPayments) {
            entries.add(new LedgerItem(
                    payment.getPaymentDateTime(),
                    payment.getId(),
                    "Payment",
                    false,
                    List.of("Method: " + payment.getPaymentMethod()),
                    amountOrZero(payment.getPaymentAmount())));
        }
        return entries;
    }

    private String commissionPurchaseItemDescription(CommissionPurchaseItems item) {
        String vegetableName = item.getVegetable() == null || item.getVegetable().getName() == null
                ? "Item"
                : item.getVegetable().getName();
        String unit = textOrDefault(item.getUnits(), "kg");
        return vegetableName + " (" + quantity(item.getPocket()) + " pockets, "
                + quantity(item.getQuantity()) + " " + unit
                + " @ " + money(amountOrZero(item.getRate())) + "/" + unit
                + " = " + money(amountOrZero(item.getAmount())) + ")";
    }

    private String purchaseItemDescription(PurchaseItems item) {
        String vegetableName = item.getVegetable() == null || item.getVegetable().getName() == null
                ? "Item"
                : item.getVegetable().getName();
        String unit = textOrDefault(item.getUnits(), "kg");
        String quantity = quantity(item.getKg()) + " " + unit;
        return vegetableName + " (" + quantity(item.getPocket()) + " pockets, " + quantity
                + " @ " + money(amountOrZero(item.getPurchasePrice())) + "/" + unit
                + " = " + money(amountOrZero(item.getTotalAmount())) + ")";
    }

    private String textOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String quantity(BigDecimal value) {
        return value == null ? "0" : value.stripTrailingZeros().toPlainString();
    }

    private BigDecimal totalPurchases(List<Purchase> purchases) {
        return purchases.stream()
                .map(purchase -> amountOrZero(purchase.getNetAmount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal totalPayments(List<SupplierPayment> payments) {
        return payments.stream()
                .map(payment -> amountOrZero(payment.getPaymentAmount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal totalCommissionPurchases(List<CommissionPurchase> purchases) {
        return purchases.stream()
                .map(purchase -> amountOrZero(purchase.getSupplierpayableAmount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal totalCommissionPayments(List<SupplierCommissionPayment> payments) {
        return payments.stream()
                .map(payment -> amountOrZero(payment.getPaymentAmount()))
                .reduce(ZERO, BigDecimal::add);
    }

    private BigDecimal commissionAmount(CommissionPurchase purchase) {
        return amountOrZero(purchase.getTotalVegetableAmount())
                .multiply(amountOrZero(purchase.getCommissionRate()))
                .divide(BigDecimal.valueOf(100));
    }

    private BigDecimal amountOrZero(BigDecimal amount) {
        return amount == null ? ZERO : amount;
    }

    private void writePdf(
            PDDocument document,
            Supplier supplier,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal openingBalance,
            List<LedgerItem> entries) throws IOException {
        PDType1Font regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        PDType1Font bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        List<LedgerRow> rows = ledgerRows(entries, openingBalance, regular);
        List<List<LedgerRow>> pages = paginate(rows);
        BigDecimal purchasesTotal = entries.stream()
                .filter(LedgerItem::increasesBalance)
                .map(LedgerItem::amount)
                .reduce(ZERO, BigDecimal::add);
        BigDecimal paymentsTotal = entries.stream()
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
                drawLetterhead(content, bold, regular, supplier, periodStart, periodEnd);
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
                            "", "", "TOTAL", money(purchasesTotal), money(paymentsTotal), "", true);
                    tableBottom = drawRow(content, regular, bold, totalRow, tableBottom, SUMMARY_ROW_HEIGHT);
                    LedgerRow closingRow = new LedgerRow(
                            "", "", "CLOSING BALANCE", "", "", balanceText(closingBalance(entries, openingBalance)), true);
                    tableBottom = drawRow(content, regular, bold, closingRow, tableBottom, SUMMARY_ROW_HEIGHT);
                }

                drawVerticalBorders(content, tableBottom);
                drawCenteredText(content, regular, 8, 297.5f, 27,
                        "Page " + (pageIndex + 1) + " of " + pages.size(), 90, 90, 90);
            }
        }
    }

    private List<LedgerRow> ledgerRows(
            List<LedgerItem> entries,
            BigDecimal openingBalance,
            PDType1Font font) throws IOException {
        List<LedgerRow> rows = new ArrayList<>();
        BigDecimal balance = openingBalance;
        for (LedgerItem entry : entries) {
            if (entry.increasesBalance()) {
                balance = balance.add(entry.amount());
            } else {
                balance = balance.subtract(entry.amount());
            }

            List<String> details = new ArrayList<>(entry.details());
            String firstDetail = details.isEmpty() ? "" : details.remove(0);
            List<String> firstLines = wrapText(font, firstDetail, 8, COLUMN_X[3] - COLUMN_X[2] - 8);
            rows.add(new LedgerRow(
                    entry.date().format(DATE_FORMAT),
                    entry.type() + (entry.increasesBalance() ? "" : " #" + entry.id()),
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
            int end = Math.min(start + MAX_ROWS_PER_PAGE, rows.size());
            pages.add(rows.subList(start, end));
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
            Supplier supplier,
            LocalDate periodStart,
            LocalDate periodEnd) throws IOException {
        drawCenteredText(content, bold, 20, 297.5f, 756, "NCM", 24, 38, 122);
        drawCenteredText(content, regular, 9, 297.5f, 739,
                "New vegetable market, Purushottampur, Ganjam, Odisha", 42, 42, 42);
        drawCenteredText(content, regular, 9, 297.5f, 724,
                "Mob. No. 6372550991/8328940374 9937553645", 42, 42, 42);

        String from = periodStart == null ? "-" : periodStart.format(DATE_FORMAT);
        String to = periodEnd.format(DATE_FORMAT);
        String account = "(Account of " + pdfSafe(supplier.getName()) + " :)"
                + "     From " + from + " To " + to;
        drawCenteredText(content, bold, 10, 297.5f, 695, account, 112, 38, 38);
    }

    private float drawTableHeader(PDPageContentStream content, PDType1Font bold) throws IOException {
        float bottom = TABLE_TOP - HEADER_ROW_HEIGHT;
        drawHorizontalLine(content, TABLE_TOP);
        String[] headers = {"DATE", "TYPE", "DETAILS", "AMOUNT", "PAID", "TOTAL"};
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
                row.amount(), row.paid(), row.balance()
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
        return money(balance.abs()) + (balance.signum() < 0 ? " Dr." : " Cr.");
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
            boolean increasesBalance,
            List<String> details,
            BigDecimal amount) {
    }

    private record LedgerRow(
            String date,
            String type,
            String details,
            String amount,
            String paid,
            String balance,
            boolean bold) {
        private static LedgerRow detail(String details) {
            return new LedgerRow("", "", details, "", "", "", false);
        }
    }
}
