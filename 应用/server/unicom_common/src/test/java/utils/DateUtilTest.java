package utils;


import com.unicom.utils.DateUtil;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author LongYingzuo
 * @date 2024/4/10 9:42
 */
@ExtendWith(MockitoExtension.class)
class DateUtilTest {

    private static final String FORMAT_YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";

    @Test
    void testStr2dateValidDate() throws ParseException {
        String dateStr = "2023-03-27 12:34:56";
        Date expectedDate = new SimpleDateFormat(FORMAT_YYYY_MM_DD_HH_MM_SS).parse(dateStr);
        Date actualDate = DateUtil.str2date(dateStr);
        assertEquals(expectedDate, actualDate);
    }


    @Test
    void testDate2StrWithDefaultFormat() {
        Date date = new Date();
        String expectedStr = new SimpleDateFormat(FORMAT_YYYY_MM_DD_HH_MM_SS).format(date);
        String actualStr = DateUtil.date2Str(date);
        assertEquals(expectedStr, actualStr);
    }

    @Test
    void testDate2StrWithCustomFormat() {
        Date date = new Date();
        String customFormat = "dd MMMM yyyy HH:mm:ss";
        String expectedStr = new SimpleDateFormat(customFormat).format(date);
        String actualStr = DateUtil.date2Str(date, customFormat);
        assertEquals(expectedStr, actualStr);
    }

    @Test
    void testDate2StrWithNullDate() {
        assertEquals("", DateUtil.date2Str(null));
    }

    @Test
    void testDate2StrWithEmptyFormat() {
        Date date = new Date();
        String expectedStr = new SimpleDateFormat(FORMAT_YYYY_MM_DD_HH_MM_SS).format(date);
        String actualStr = DateUtil.date2Str(date, "");
        assertEquals(expectedStr, actualStr);
    }

    @Test
    void testDate2StrWithNullFormat() {
        Date date = new Date();
        String expectedStr = new SimpleDateFormat(FORMAT_YYYY_MM_DD_HH_MM_SS).format(date);
        String actualStr = DateUtil.date2Str(date, null);
        assertEquals(expectedStr, actualStr);
    }

    @Test
    void testGetSeqString() {
        String currentTimeStr = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        String seqString = DateUtil.getSeqString();
        assertEquals(currentTimeStr.substring(0, 14), seqString.substring(0, 14));
    }

    @Test
    void testFormatDateToStr() throws ParseException {
        Date date = new SimpleDateFormat("yyyy-MM-dd").parse("2023-03-15");
        String formattedDate = DateUtil.formatDateToStr(date, "yyyyMMdd");
        assertEquals("20230315", formattedDate);
    }

    @Test
    void testGetCurrentDate() {
        String currentDate = DateUtil.getCurrentDate();
        Assertions.assertNotNull(currentDate);
        assertEquals(14, currentDate.length());
    }

    @Test
    void testGetCurrentTimestamp() {
        java.sql.Timestamp timestamp = DateUtil.getCurrentTimestamp();
        Assertions.assertNotNull(timestamp);
    }


    @Test
    void testGetCurrentTimeStr() {
        String currentTimeStr = DateUtil.getCurrentTimeStr(null);
        Assertions.assertNotNull(currentTimeStr);
    }



    @Test
    void testGetRevTime() {
        String revTime = DateUtil.getRevTime();
        Assertions.assertNotNull(revTime);
        assertEquals(14, revTime.length());

        // Check if the date is actually one day ahead
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DATE, 1);
        String expectedDate = new SimpleDateFormat("yyyyMMddHHmmss").format(calendar.getTime());
        // Since we can't guarantee the exact time of the test execution, we only compare the date part
        assertEquals(true, revTime.substring(0, 8).equals(expectedDate.substring(0, 8)));
    }

    @Test
    void testCompareDate() {
        assertEquals(1, DateUtil.compareDate("20230316", "20230315", "yyyyMMdd"));
        assertEquals(-1, DateUtil.compareDate("20230314", "20230315", "yyyyMMdd"));
        assertEquals(0, DateUtil.compareDate("20230315", "20230315", "yyyyMMdd"));
    }

    @Test
    void testMinusDateByMinute() throws ParseException {
        Date now = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse("2023-03-15 12:00:00");
        Date minus30Minutes = DateUtil.minusDateByMinute(now, 30);
        Assertions.assertNotNull(minus30Minutes);

        Calendar cal = Calendar.getInstance();
        cal.setTime(minus30Minutes);
        int minute = cal.get(Calendar.MINUTE);
        Assertions.assertTrue(minute == 30 || minute == 29); // Depending on whether the original minute was 0 or not
    }

    @Test
    void testAddDay() throws Exception {
        Date date = new SimpleDateFormat("yyyy-MM-dd").parse("2023-07-01");
        Date newDate = DateUtil.addDay(date, 5);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        assertEquals("2023-07-06", sdf.format(newDate));
    }

    @Test
    void testGetCurrentWeek() {
        int currentWeek = DateUtil.getCurrentWeek();
        Assertions.assertTrue(currentWeek >= 1 && currentWeek <= 7);
    }

    @Test
    void testIsValidDateTime_ValidDate() {
        String validDate = "20230701123456";
        Assertions.assertTrue(DateUtil.isValidDateTime(validDate));
    }

    @Test
    void testIsValidDateTime_InvalidDate() {
        String invalidDate = "20230229123456"; // 2023 is not a leap year
        Assertions.assertFalse(DateUtil.isValidDateTime(invalidDate));
    }

    @Test
    void testIsValidDateTime_EmptyDate() {
        Assertions.assertFalse(DateUtil.isValidDateTime(""));
    }

    @Test
    void testSubDate() throws ParseException {
        String date1 = "2023-07-06";
        String date2 = "2023-07-01";
        long days = DateUtil.subDate(date1, date2, "yyyy-MM-dd");
        assertEquals(5, days);
    }

    @Test
    void testSubDateMin() throws ParseException {
        String date1 = "2023-07-06 12:00:00";
        String date2 = "2023-07-01 00:00:00";
        long minutes = DateUtil.subDateMin(date1, date2, "yyyy-MM-dd HH:mm:ss");
        assertEquals(475200, minutes);
    }

    @Test
    void testMinusDateBySecond_Subtract() throws ParseException {
        String date = "2023-07-06 12:00:00";
        int second = -60;
        String newDate = DateUtil.minusDateBySecond(date, second, "yyyy-MM-dd HH:mm:ss");
        assertEquals("2023-07-06 11:59:00", newDate);
    }

    @Test
    void testMinusDateBySecond_Add() throws ParseException {
        String date = "2023-07-06 12:00:00";
        int second = 60;
        String newDate = DateUtil.minusDateBySecond(date, second, "yyyy-MM-dd HH:mm:ss");
        assertEquals("2023-07-06 12:01:00", newDate);
    }

    @Test
    void testCompareDateWithInvalidDate() {
        // 使用一个无效的日期字符串来触发ParseException
        String invalidDate = "invalid-date";
        String validDate = "2023-04-01";
        String format = "yyyy-MM-dd";

        int result = DateUtil.compareDate(invalidDate, validDate, format);

        // 验证当解析异常时，方法返回0
        assertEquals(0, result, "Expected 0 when comparing an invalid date");
    }

    @Test
    void testSubDateWithInvalidDate() {
        // 使用无效的日期字符串来触发ParseException
        String invalidDate = "invalid-date";
        String validDate = "2023-04-01";
        String format = "yyyy-MM-dd";

        long result = DateUtil.subDate(invalidDate, validDate, format);

        // 验证当解析异常时，方法返回0
        assertEquals(0, result, "Expected 0 when comparing an invalid date");
    }

    @Test
    void testSubDateMinWithInvalidDate() {
        // 使用无效的日期字符串来触发ParseException
        String invalidDate = "invalid-date";
        String validDate = "2023-04-01";
        String format = "yyyy-MM-dd";

        long result = DateUtil.subDateMin(invalidDate, validDate, format);

        // 验证当解析异常时，方法返回0
        assertEquals(0, result, "Expected 0 when calculating minutes with an invalid date");
    }

    @Test
    void testMinusDateBySecondWithInvalidDate() {
        // 使用一个无效的日期字符串来触发ParseException
        String invalidDate = "invalid-date";
        int seconds = 60;
        String format = "yyyy-MM-dd HH:mm:ss";

        String result = DateUtil.minusDateBySecond(invalidDate, seconds, format);

        // 验证当解析异常时，方法返回null
        Assertions.assertNull(result, "Expected null when subtracting seconds from an invalid date");
    }

    @Test
    void testStr2dateWithInvalidDate() {
        // 使用一个无效的日期字符串来触发ParseException
        String invalidDate = "invalid-date";
        String format = "yyyy-MM-dd";

        Date result = DateUtil.str2date(invalidDate, format);

        // 验证当解析异常时，方法返回null
        Assertions.assertNull(result, "Expected null when converting an invalid date string to Date");
    }

}
