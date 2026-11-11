package com.cerouno.mythrift.games.ng.service.implementation;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A relationship is one person even when the story reveals more of their name or a new role. No database, no AI. */
class StoryRelationshipNameTest {

    private static Object call(String method, Class<?>[] types, Object... args) throws Exception {
        Method m = StoryServiceImpl.class.getDeclaredMethod(method, types);
        m.setAccessible(true);
        return m.invoke(null, args);
    }

    private static boolean same(String a, String b) throws Exception {
        return (boolean) call("sameCharacter", new Class<?>[]{String.class, String.class}, a, b);
    }

    private static String base(String name) throws Exception {
        return (String) call("baseName", new Class<?>[]{String.class}, name);
    }

    private static String role(String name, String fallback) throws Exception {
        return (String) call("roleOf", new Class<?>[]{String.class, String.class}, name, fallback);
    }

    @Test
    void moreOfANameIsTheSamePerson() throws Exception {
        assertTrue(same("Yuki", "Yuki Minase"));
        assertTrue(same("Yuki Minase", "Yuki"));
        assertTrue(same("Ren", "Captain Ren"));
        assertTrue(same("yuki", "Yuki Minase"));
    }

    @Test
    void differentPeopleStayApart() throws Exception {
        assertFalse(same("Yuki", "Hina"));
        assertFalse(same("Yuki Minase", "Yuki Tanaka"));
        assertFalse(same("Kaede", "Kaede's Father"));
        assertFalse(same("", "Yuki"));
    }

    @Test
    void namesAndRolesSplit() throws Exception {
        assertEquals("Yuki Minase", base("Yuki Minase (Healer)"));
        assertEquals(" (Deceased)", role("Pip (Deceased)", "Pip Fen (Scout)"));
        assertEquals(" (Scout)", role("Pip", "Pip Fen (Scout)"));
        assertEquals("", role("Pip", "Pip Fen"));
    }
}
