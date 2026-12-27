package com.rice.trade.service;

import com.rice.trade.enums.BusinessType;
import com.rice.trade.exception.BusinessException;
import com.rice.trade.mapper.OrderNumberMapper;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderNumberService {
    private final OrderNumberMapper mapper;

    public OrderNumberService(OrderNumberMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public String next(BusinessType type, LocalDate date) {
        if (date == null || date.getYear() < 1000 || date.getYear() > 9999) {
            throw new BusinessException("单据日期无效");
        }
        String code = switch (type) {
            case PURCHASE -> "BY";
            case SALE -> "XS";
        };
        String prefix = code + date.format(DateTimeFormatter.BASIC_ISO_DATE);
        // 同类同日共用一行，行锁随建单事务释放，建单失败时计数也回滚。
        mapper.increment(prefix);
        int number = mapper.current(prefix);
        if (number > 9999) {
            throw new BusinessException(date + (type == BusinessType.PURCHASE ? " 的采购单" : " 的销售单") + "已达 9999 张上限");
        }
        return prefix + String.format(Locale.ROOT, "%04d", number);
    }
}
