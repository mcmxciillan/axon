package com.mcmxciillan.axon.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PiiStripperTest {

    @Test
    void strips_email_phone_url_name_ssn() throws Exception {
        // access via reflection because PiiStripper is package-private static inner
        var method = ForumService.class.getDeclaredClasses()[0].getDeclaredMethod("strip", String.class);
        method.setAccessible(true);
        String input = "Contact John Doe at john@example.com, 919-555-1234, www.example.com, SSN 123-45-6789";
        String out = (String) method.invoke(null, input);
        assertThat(out)
                .doesNotContain("john@example.com")
                .doesNotContain("919-555-1234")
                .doesNotContain("www.example.com")
                .doesNotContain("John Doe")
                .doesNotContain("123-45-6789");
    }
}
