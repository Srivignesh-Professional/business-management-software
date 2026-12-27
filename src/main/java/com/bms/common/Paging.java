package com.bms.common;
import java.util.*;
import org.springframework.stereotype.Component;
/** 20 rows per page. Used from templates as @paging.slice(items, page) and @paging.pages(items). */
@Component("paging")
public class Paging {
  public static final int SIZE = 20;
  public List<?> slice(Collection<?> all, int page) {
    var l = new ArrayList<>(all); int from = Math.min(Math.max(0, (page - 1) * SIZE), l.size());
    return l.subList(from, Math.min(l.size(), from + SIZE));
  }
  public int pages(Collection<?> all){ return Math.max(1, (all.size() + SIZE - 1) / SIZE); }
}
