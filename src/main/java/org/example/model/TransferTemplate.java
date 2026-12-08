package org.example.model;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

public class TransferTemplate {
    private final UUID id;
    private String name;
    private final UUID personId;
    private final UUID accountToId;
    private final UUID accountFromId;
    private BigDecimal amount;
    private String description;

    public TransferTemplate(UUID id, String name, UUID personId, UUID accountFromId, UUID accountToId, BigDecimal amount, String description) {
        this.id = id;
        this.name = name;
        this.personId = personId;
        this.accountToId = accountToId;
        this.accountFromId = accountFromId;
        this.amount = amount;
        this.description = description;
    }

    public TransferTemplate(String name, UUID personId, UUID accountFromId, UUID accountToId, BigDecimal amount, String description) {
        this(UUID.randomUUID(), name, personId, accountFromId, accountToId, amount, description);
    }

    public TransferTemplate(String name, UUID personId, UUID accountFromId, UUID accountToId, BigDecimal amount) {
        this(UUID.randomUUID(), name, personId, accountFromId, accountToId, amount, null);
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public UUID getPersonId() {
        return personId;
    }

    public UUID getAccountToId() {
        return accountToId;
    }

    public UUID getAccountFromId() {
        return accountFromId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getDescription() {
        return description;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        TransferTemplate that = (TransferTemplate) o;
        return Objects.equals(getId(), that.getId())
                && Objects.equals(getName(), that.getName())
                && Objects.equals(getPersonId(), that.getPersonId())
                && Objects.equals(getAccountToId(), that.getAccountToId())
                && Objects.equals(getAccountFromId(), that.getAccountFromId())
                && getAmount().compareTo(that.getAmount()) == 0
                && Objects.equals(getDescription(), that.getDescription());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getName(), getPersonId(), getAccountToId(), getAccountFromId(), getAmount(), getDescription());
    }

    @Override
    public String toString() {
        return "TransferTemplate{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", personId=" + personId +
                ", accountToId=" + accountToId +
                ", accountFromId=" + accountFromId +
                ", amount=" + amount +
                ", description='" + description + '\'' +
                '}';
    }
}
