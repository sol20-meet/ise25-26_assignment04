package de.seuhd.campuscoffee.data.persistence;

import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/**
 * Repository for persisting point-of-sale (POS) entities.
 */
public interface PosRepository extends JpaRepository<PosEntity, Long> {
    @Modifying
    @Transactional
    @Query(value = "ALTER SEQUENCE pos_seq RESTART WITH 1", nativeQuery = true)
    void resetSequence();

    /**
     * Finds a POS by name, street, house number, and city.
     * Used for idempotent upsert operations.
     *
     * @param name the POS name
     * @param street the street name
     * @param houseNumber the house number (as string, e.g., "21" or "21a")
     * @param city the city name
     * @return Optional containing the POS entity if found
     */
    @Query("SELECT p FROM PosEntity p WHERE p.name = :name " +
           "AND p.address.street = :street " +
           "AND CAST(p.address.houseNumber AS string) = :houseNumber " +
           "AND p.address.city = :city")
    Optional<PosEntity> findByNameAndAddress(String name, String street, Integer houseNumber, String city);

    /**
     * Finds the first POS by name, street, house number, and city.
     * Used for idempotent upsert operations.
     *
     * @param name the POS name
     * @param street the street name
     * @param houseNumber the house number as string (e.g., "21" or "21a")
     * @param city the city name
     * @return Optional containing the first POS entity if found
     */
    default Optional<PosEntity> findFirstByNameAndStreetAndHouseNumberAndCity(
            String name, String street, String houseNumber, String city) {
        // Parse house number to extract numeric part
        String numericPart = houseNumber != null ? houseNumber.replaceAll("[^0-9]", "") : "";
        Integer houseNumberInt = numericPart.isEmpty() ? null : Integer.parseInt(numericPart);
        
        return findAll().stream()
                .filter(p -> name != null && name.equals(p.getName()))
                .filter(p -> street != null && street.equals(p.getAddress() != null ? p.getAddress().getStreet() : null))
                .filter(p -> {
                    if (p.getAddress() == null || p.getAddress().getHouseNumber() == null) {
                        return houseNumberInt == null;
                    }
                    String entityHouseNumber = p.getAddress().getHouseNumber().toString();
                    if (p.getAddress().getHouseNumberSuffix() != null) {
                        entityHouseNumber += p.getAddress().getHouseNumberSuffix();
                    }
                    return houseNumber.equals(entityHouseNumber);
                })
                .filter(p -> city != null && city.equals(p.getAddress() != null ? p.getAddress().getCity() : null))
                .findFirst();
    }
}
