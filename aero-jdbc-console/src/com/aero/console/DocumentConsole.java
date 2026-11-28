package com.aero.console;

import com.aero.bo.LeaseDocumentBO;
import com.aero.enums.DocumentType;
import com.aero.enums.Permission;
import com.aero.exception.AeroException;
import com.aero.pojo.LeaseDocumentPOJO;
import com.aero.pojo.LeasePOJO;
import com.aero.service.DocumentService;
import com.aero.service.LeaseService;
import com.aero.util.Session;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DocumentConsole {
    private final DocumentService documentService = new DocumentService();
    private final LeaseService leaseService = new LeaseService();

    public void display() {
        while (true) {
            boolean canUpload = Permission.isAllowed(Session.getRole(), Permission.DOCUMENT_UPLOAD);
            System.out.println("\n--- Lease Document Management ---");
            System.out.println(" 1. List Documents by Lease (US-15)");
            System.out.println(" 2. Download Document (US-15)");
            if (canUpload) {
                System.out.println(" 3. Upload Lease Document (US-14)");
            }
            System.out.println(" 0. Back to Main Menu");
            System.out.println("---------------------------------");

            String choice = ConsoleIO.readLine("Enter option", "0");
            if ("0".equals(choice)) break;
            switch (choice) {
                case "1": handleList(); break;
                case "2": handleDownload(); break;
                case "3": if (canUpload) handleUpload(); else ConsoleIO.printError("Permission denied."); break;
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

            List<LeaseDocumentPOJO> list = documentService.listByLease(lease.getId());
            List<String> headers = Arrays.asList("ID", "Code", "Type", "Ver", "File Name", "Size (bytes)", "Uploaded At", "Uploader");
            List<List<String>> rows = new ArrayList<>();
            for (LeaseDocumentPOJO d : list) {
                rows.add(Arrays.asList(
                    String.valueOf(d.getId()),
                    d.getCode(),
                    d.getDocumentType(),
                    String.valueOf(d.getVersionNo()),
                    d.getFileName(),
                    String.valueOf(d.getSizeBytes()),
                    d.getUploadedAt() != null ? d.getUploadedAt().toString() : "",
                    d.getUploaderName()
                ));
            }

            System.out.println("\nDocuments for Lease " + lease.getCode() + ":");
            TablePrinter.printTable(headers, rows);
            ConsoleIO.pressEnterToContinue();
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        }
    }

    private void handleUpload() {
        try {
            System.out.println("\n--- Upload Lease Document ---");
            String code = ConsoleIO.readMandatoryLine("Lease Code (e.g. LSE-0001)");
            LeasePOJO lease = leaseService.findByCode(code);
            if (lease == null) {
                ConsoleIO.printError("Lease not found.");
                return;
            }

            String filePath = ConsoleIO.readMandatoryLine("Local File Path");
            File file = new File(filePath);

            System.out.println("Document Types: Contract, Amendment, Other");
            String typeStr = ConsoleIO.readMandatoryLine("Document Type");
            DocumentType docType = DocumentType.fromString(typeStr);

            LeaseDocumentBO bo = new LeaseDocumentBO();
            bo.setLeaseId(lease.getId());
            bo.setLocalFile(file);
            bo.setDocumentType(docType);
            bo.validateUpload();

            String docCode = documentService.upload(lease.getId(), file, docType.getValue());
            ConsoleIO.printOk("Document uploaded successfully with Code: " + docCode);
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Upload failed: " + e.getMessage());
        }
    }

    private void handleDownload() {
        try {
            long docId = ConsoleIO.readInt("Enter Document ID to download", null);
            File dest = documentService.download(docId);
            ConsoleIO.printOk("File downloaded successfully to: " + dest.getAbsolutePath());
        } catch (ConsoleIO.CancelException e) {
            ConsoleIO.printWarn(e.getMessage());
        } catch (AeroException e) {
            ConsoleIO.printError(e.getMessage());
        } catch (Exception e) {
            ConsoleIO.printError("Download failed: " + e.getMessage());
        }
    }
}
