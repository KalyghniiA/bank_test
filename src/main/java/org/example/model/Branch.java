package org.example.model;

import java.time.LocalTime;
import java.util.Objects;

public class Branch {
    private final int id;
    private String branchName;
    private final String city;
    private LocalTime openTime;
    private LocalTime closeTime;

    public Branch(int id, String branchName, String city, LocalTime openTime, LocalTime closeTime) {
        this.id = id;
        this.branchName = branchName;
        this.city = city;
        this.openTime = openTime;
        this.closeTime = closeTime;
    }

    public Branch(int id, String branchName, String city) {
        this.id = id;
        this.branchName = branchName;
        this.city = city;
        openTime = LocalTime.of(9, 0);
        closeTime = LocalTime.of(21, 0);
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public void setOpenTime(LocalTime openTime) {
        this.openTime = openTime;
    }

    public void setCloseTime(LocalTime closeTime) {
        this.closeTime = closeTime;
    }

    public int getId() {
        return id;
    }

    public String getBranchName() {
        return branchName;
    }

    public String getCity() {
        return city;
    }

    public LocalTime getOpenTime() {
        return openTime;
    }

    public LocalTime getCloseTime() {
        return closeTime;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Branch branch = (Branch) o;
        return getId() == branch.getId() && Objects.equals(getBranchName(), branch.getBranchName()) && Objects.equals(getCity(), branch.getCity()) && Objects.equals(getOpenTime(), branch.getOpenTime()) && Objects.equals(getCloseTime(), branch.getCloseTime());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId(), getBranchName(), getCity(), getOpenTime(), getCloseTime());
    }

    @Override
    public String toString() {
        return "Branch{" +
                "id=" + id +
                ", branchName='" + branchName + '\'' +
                ", city='" + city + '\'' +
                ", openTime=" + openTime +
                ", closeTime=" + closeTime +
                '}';
    }
}
