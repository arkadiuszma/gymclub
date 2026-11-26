package pl.gymclub.domain;

import java.time.LocalDate;

public class TimePass extends Pass {

    public TimePass(PassId id, MemberId memberId, ValidityPeriod validity) {
        super(id, memberId, validity);
    }

    public void extendByDays(long days) {
        replaceValidity(validity().extendByDays(days));
    }

    @Override
    public void registerUsageOn(LocalDate date) {}

    @Override
    public boolean canRefundUsage() {
        return false;
    }

    @Override
    public void refundUsage() {}
}
