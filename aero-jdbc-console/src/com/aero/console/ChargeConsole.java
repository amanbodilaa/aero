package com.aero.console;

import com.aero.bo.LeaseChargeBO;
import com.aero.enums.ChargeType;
import com.aero.enums.Frequency;
import com.aero.enums.Permission;
import com.aero.exception.AeroException;
import com.aero.pojo.LeaseChargePOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.service.ChargeService;
import com.aero.service.LeaseService;
import com.aero.util.Session;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ChargeConsole {
    private final ChargeService chargeService = new ChargeService();
    private final LeaseService leaseService = new LeaseService();

    public void display() {
        while (true) {
            boolean canWrite = Permission.isAllowed(Session.getRole(), Permission.CHARGE_CREATE);
            System.out.println("\n--- Lease Charges & Rate Configuration ---");
            System.out.println(" 1. View Charges by Lease (US-22)");
            System.out.println(" 2. Estimate Expected Billing (US-23)");
            if (canWrite) {
                System.out.println(" 3. Record / Update Lease Charge (US-22)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("------------------------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleList(); break;
                case "2": handleEstimate(); break;
                case "3": if (canWrite) handleSave(); else ConsoleIO.printError("Permission denied."); break;
                default: ConsoleIO.printError("Invalid option."); break;
            }
        }
    }

    private void handleList() {
        try {
            String code = ConsoleIO.readMandatoryLine("Enter Lease Code (e.g. LSE-0001)");
            LeasePOJO lease = leaseService.findByCode(code);
            if (lease == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            List<LeaseChargePOJO> list = chargeService.listByLease(lease.getId());
            List<String> headers = Arrays.asList("Code", "Charge Type", "Rate", "Frequency", "Effective Date");
            List<List<String>> rows = new ArrayList<>();
            for (LeaseChargePOJO c : list) {
                rows.add(Arrays.asList(
                    c.getCode(),
                    c.getChargeType(),
                    c.getRate() != null ? (c.getRate().toPlainString() + " " + lease.getCurrency()) : "",
                    c.getFrequency(),
                    c.getEffectiveDate() != null ? c.getEffectiveDate().toString() : ""
                ));
            }

            System.out.println("\nConfigured Charges for " + lease.getCode() + ":");
            TablePrinter.printTable(headers, rows);
            ConsoleIO.pressEnterToContinue();
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleEstimate() {
        try {
            String code = ConsoleIO.readMandatoryLine("Enter Lease Code");
            LeasePOJO lease = leaseService.findByCode(code);
            if (lease == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            LocalDate start = ConsoleIO.readDate("Period Start Date", lease.getStartDate());
            LocalDate end = ConsoleIO.readDate("Period End Date", lease.getEndDate());

            BigDecimal expected = chargeService.calculateExpected(lease.getId(), start, end);
            System.out.println("\n------------------------------------------------");
            System.out.printf("Estimated Expected Billing for %s (%s to %s):\n", lease.getCode(), start, end);
            System.out.printf(">> Amount: %s %s\n", expected.toPlainString(), lease.getCurrency());
            System.out.println("------------------------------------------------");
            ConsoleIO.pressEnterToContinue();
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleSave() {
        try {
            System.out.println("\n--- Record / Update Charge ---");
            String code = ConsoleIO.readMandatoryLine("Lease Code (e.g. LSE-0001)");
            LeasePOJO lease = leaseService.findByCode(code);
            if (lease == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            System.out.println("Charge Types: Base Lease Rate, Maintenance, Insurance, Other");
            String typeStr = ConsoleIO.readMandatoryLine("Charge Type");
            ChargeType type = ChargeType.fromString(typeStr);

            String rateStr = ConsoleIO.readMandatoryLine("Rate (" + lease.getCurrency() + ")");
            BigDecimal rate = new BigDecimal(rateStr);

            System.out.println("Frequencies: Daily, Monthly");
            String freqStr = ConsoleIO.readMandatoryLine("Frequency");
            Frequency freq = Frequency.fromString(freqStr);

            LocalDate effDate = ConsoleIO.readDate("Effective Date", lease.getStartDate());

            LeaseChargeBO bo = new LeaseChargeBO();
            bo.setLeaseId(lease.getId());
            bo.setChargeType(type);
            bo.setRate(rate);
            bo.setFrequency(freq);
            bo.setEffectiveDate(effDate);

            bo.validate();
            String chgCode = chargeService.saveCharge(bo.toPojo());
            ConsoleIO.printOk("Charge saved successfully with Code: " + chgCode);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }
}
