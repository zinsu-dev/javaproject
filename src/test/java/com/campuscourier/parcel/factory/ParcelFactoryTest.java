package com.campuscourier.parcel.factory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campuscourier.parcel.model.BulkFreight;
import com.campuscourier.parcel.model.DeliveryStatus;
import com.campuscourier.parcel.model.DocumentParcel;
import com.campuscourier.parcel.model.FragileParcel;
import com.campuscourier.parcel.model.Parcel;
import com.campuscourier.parcel.model.ParcelType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

/**
 * Factory tests WITHOUT Spring or a database: the factory is a plain
 * class, so direct construction is all the setup needed.
 */
class ParcelFactoryTest {

    private final ParcelFactory factory = new ParcelFactory();

    private static final BigDecimal WEIGHT = new BigDecimal("2.000");

    @Test
    void createsDocumentParcel() {
        Parcel parcel = factory.create(
                ParcelType.DOCUMENT, "Ama", "Kofi", "Hall A", "Library", WEIGHT);

        assertTrue(parcel instanceof DocumentParcel);
        assertEquals(ParcelType.DOCUMENT, parcel.getParcelType());
        assertEquals(DeliveryStatus.PENDING, parcel.getStatus());
        assertTrue(parcel.getTrackingId().startsWith("CC-"));
    }

    @Test
    void createsFragileParcel() {
        Parcel parcel = factory.create(
                ParcelType.FRAGILE, "Ama", "Kofi", "Hall A", "Library", WEIGHT);

        assertTrue(parcel instanceof FragileParcel);
        assertEquals(ParcelType.FRAGILE, parcel.getParcelType());
    }

    @Test
    void createsBulkFreight() {
        Parcel parcel = factory.create(
                ParcelType.BULK, "Dept", "Store", "Gate", "Faculty", WEIGHT);

        assertTrue(parcel instanceof BulkFreight);
        assertEquals(ParcelType.BULK, parcel.getParcelType());
    }

    @Test
    void copiesAllFieldsIntoTheSubclass() {
        Parcel parcel = factory.create(
                ParcelType.DOCUMENT, "Ama", "Kofi", "Hall A", "Library", WEIGHT);

        assertEquals("Ama", parcel.getSenderName());
        assertEquals("Kofi", parcel.getRecipientName());
        assertEquals("Hall A", parcel.getPickupLocation());
        assertEquals("Library", parcel.getDestination());
        assertEquals(WEIGHT, parcel.getWeight());
    }

    @Test
    void nullTypeIsRejected() {
        assertThrows(NullPointerException.class, () ->
                factory.create(null, "A", "B", "X", "Y", WEIGHT));
    }

    @Test
    void invalidWeightIsRejectedByTheEntity() {
        // The factory delegates validation to the entity constructor.
        assertThrows(IllegalArgumentException.class, () ->
                factory.create(ParcelType.DOCUMENT, "A", "B", "X", "Y", BigDecimal.ZERO));
    }
}
