package com.aero.test.bo;

import com.aero.bo.AssetBO;
import com.aero.enums.AssetStatus;
import com.aero.enums.AssetType;
import com.aero.exception.ValidationException;
import com.aero.pojo.AssetPOJO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

public class AssetBOTest {

    @Test
    @DisplayName("AssetBO: Valid asset passes validation")
    public void testValidAsset() {
        AssetBO bo = new AssetBO();
        bo.setName("Boeing 737-800");
        bo.setAssetType(AssetType.AIRCRAFT);
        bo.setSerialNumber("SN-B737-991");
        bo.setAcquisitionDate(LocalDate.now().minusMonths(6));
        bo.setStatus(AssetStatus.AVAILABLE);

        assertDoesNotThrow(bo::validate);
    }

    @Test
    @DisplayName("AssetBO: Blank name throws ValidationException")
    public void testBlankNameFails() {
        AssetBO bo = new AssetBO();
        bo.setName("  ");
        bo.setAssetType(AssetType.AIRCRAFT);
        bo.setSerialNumber("SN-12345");
        bo.setAcquisitionDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("AssetBO: Null asset type throws ValidationException")
    public void testNullAssetTypeFails() {
        AssetBO bo = new AssetBO();
        bo.setName("Turbofan Engine");
        bo.setAssetType(null);
        bo.setSerialNumber("SN-12345");
        bo.setAcquisitionDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("AssetBO: Serial number exceeding 50 chars fails")
    public void testSerialNumberTooLongFails() {
        AssetBO bo = new AssetBO();
        bo.setName("Avionics Unit");
        bo.setAssetType(AssetType.AVIONICS);
        bo.setSerialNumber("S".repeat(51));
        bo.setAcquisitionDate(LocalDate.now());

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("AssetBO: Future acquisition date throws ValidationException")
    public void testFutureAcquisitionFails() {
        AssetBO bo = new AssetBO();
        bo.setName("Ground Tug");
        bo.setAssetType(AssetType.GROUND_EQUIPMENT);
        bo.setSerialNumber("GT-001");
        bo.setAcquisitionDate(LocalDate.now().plusDays(1));

        assertThrows(ValidationException.class, bo::validate);
    }

    @Test
    @DisplayName("AssetBO: Default status becomes Available when null")
    public void testDefaultStatus() {
        AssetBO bo = new AssetBO();
        bo.setName("Ground Tug");
        bo.setAssetType(AssetType.GROUND_EQUIPMENT);
        bo.setSerialNumber("GT-001");
        bo.setAcquisitionDate(LocalDate.now());
        bo.setStatus(null);

        bo.validate();
        assertEquals(AssetStatus.AVAILABLE, bo.getStatus());
    }

    @Test
    @DisplayName("AssetBO: toPojo and fromPojo bidirectional conversion")
    public void testToAndFromPojo() {
        AssetBO bo = new AssetBO();
        bo.setId(5L);
        bo.setCode("AST-0005");
        bo.setName("Engine CFM");
        bo.setAssetType(AssetType.ENGINE);
        bo.setSerialNumber("EN-999");
        bo.setAcquisitionDate(LocalDate.of(2023, 5, 20));
        bo.setStatus(AssetStatus.UNDER_MAINTENANCE);

        AssetPOJO pojo = bo.toPojo();
        assertEquals("AST-0005", pojo.getCode());
        assertEquals("Engine", pojo.getAssetType());
        assertEquals("Under Maintenance", pojo.getStatus());

        AssetBO restored = AssetBO.fromPojo(pojo);
        assertEquals(bo.getId(), restored.getId());
        assertEquals(bo.getAssetType(), restored.getAssetType());
        assertEquals(bo.getStatus(), restored.getStatus());
    }

    @Test
    @DisplayName("AssetBO: fromPojo handles null gracefully")
    public void testFromPojoNull() {
        assertNull(AssetBO.fromPojo(null));
    }
}
