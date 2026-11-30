package com.cerouno.mythrift.games.ng.service.implementation;

import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Art;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.CultState;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Effect;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Mod;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Money;
import com.cerouno.mythrift.games.ng.dto.custom.CultivationDtos.Sheet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** QA probes for elements and signatures: prints PASS/BUG per case, never fails. */
class CultivationSignatureQaTest {

    private static final int DAY = StoryServiceImpl.dayNumber("Day 10, Month 3, Year 1");
    private final List<String> out = new ArrayList<>();

    private static Sheet hero(int realm, int stage, String root) {
        return new Sheet(null, "Lin Feng", realm, stage, 0.0, root, null, "Azure Breath", 0, "righteous", 0, DAY - 16 * 360, List.of(),
                null, null, List.of(), List.of(), 0.0, List.of(), new Money(0, 0, 0, 10, 0, 0, 0), Map.of(), 0, null, false, null);
    }

    private static CultState state(Sheet h) {
        return new CultState(h, List.of(), 8 * 60, null, DAY, List.of(), List.of(), null, null, null, null, null, List.of(), null);
    }

    private static Effect art(String name, String grade, String element, List<Mod> mods) {
        return new Effect("art", "event", null, name, "attack", grade, null, "gain", null, null, mods, null, null, null, null, null, element);
    }

    private static Effect item(String source, String from, String name, String kind, String grade, List<Mod> mods) {
        return new Effect("item", source, from, name, kind, grade, 1, "gain", null, null, mods, null, null, null, null, null, null);
    }

    private static CultState run(CultState c, Effect... e) {
        return CultivationEffects.apply(1L, c, List.of(e), List.of(), DAY, "I take it").state();
    }

    private void check(String name, boolean ok, String detail) {
        out.add((ok ? "PASS " : "BUG  ") + name + " — " + detail);
    }

    @Test
    void probes() {
        // ---- positive ----
        CultState a = run(state(hero(1, 3, "genius:fire")), art("Blazing Palm", "Mortal-high", "fire", List.of(new Mod("bp", 0.04))));
        Art bp = a.hero().artsOrEmpty().get(0);
        check("fire art on fire root reaches Full", CultivationRules.masteryCap(bp, a.hero()) == 3, "cap " + CultivationRules.masteryCap(bp, a.hero()));
        check("Mortal signature +4% kept", Math.abs(CultivationEffects.mod(a, "bp", DAY) - 0.04) < 1e-9, "" + CultivationEffects.mod(a, "bp", DAY));

        CultState im = run(state(hero(5, 1, "average")), art("Heaven Rend", "Immortal-low", "none",
                List.of(new Mod("bp", 0.6), new Mod("sense", 1.0))));
        check("an Immortal art from no teacher is held to Heaven: +15% and sense", Math.abs(CultivationEffects.mod(im, "bp", DAY) - 0.15) < 1e-9
                && CultivationEffects.mod(im, "sense", DAY) == 1.0, CultivationEffects.mod(im, "bp", DAY) + " / " + CultivationEffects.mod(im, "sense", DAY));

        check("percent written as 10 → 0.10", Math.abs(CultivationEffects.signature(List.of(new Mod("bp", 10.0)), 4).get(0).value() - 0.10) < 1e-9, "");

        // ---- negative ----
        check("variant art on average root held at Medium",
                CultivationRules.masteryCap(new Art("Ice Fist", "attack", "ice", 1, 3, 0.0, 0.0, false), hero(1, 3, "average")) == 2, "");
        check("conceal refused at Mortal", CultivationEffects.signature(List.of(new Mod("conceal", 1.0)), 3).isEmpty(), "");
        check("unknown stat dropped", CultivationEffects.signature(List.of(new Mod("luck", 0.5)), 8).isEmpty(), "");
        check("null mods safe", CultivationEffects.signature(null, 8).isEmpty(), "");
        check("System gift ignores element", CultivationRules.masteryCap(new Art("Gift Thunder", "attack", "thunder", 0, 3, 0.0, 0.0, true),
                hero(1, 3, "average")) == 3, "");

        // ---- edge cases ----
        // 1. The same stat twice slips past the per-block cap
        List<Mod> twice = CultivationEffects.signature(List.of(new Mod("bp", 0.10), new Mod("bp", 0.10)), 4);
        double sumTwice = twice.stream().mapToDouble(Mod::value).sum();
        check("same stat twice stays within one cap", sumTwice <= 0.10 + 1e-9, "Earth sword gives " + sumTwice);

        // 2. An element written as a synonym is dropped, and no element suits everyone: the cap is bypassed
        CultState syn = run(state(hero(1, 3, "average")), art("Lightning Step", "Mortal-high", "lightning", List.of()));
        Art ls = syn.hero().artsOrEmpty().get(0);
        check("'lightning' is read as thunder (held at Medium on average root)", CultivationRules.masteryCap(ls, syn.hero()) == 2,
                "element saved as " + ls.element() + ", cap " + CultivationRules.masteryCap(ls, syn.hero()));
        CultState syn2 = run(state(hero(1, 3, "genius:fire")), art("Shadow Claw", "Mortal-high", "dark", List.of()));
        check("'dark' is read as darkness", "darkness".equals(syn2.hero().artsOrEmpty().get(0).element()),
                "element saved as " + syn2.hero().artsOrEmpty().get(0).element());

        // 3. A block on an art he can't forget is forever
        CultState blockArt = run(state(hero(1, 3, "average")), art("Blood Sacrifice Art", "Mortal-high", "none", List.of(new Mod("block:cultivate", 1.0))));
        check("an art can't block cultivation forever", !CultivationEffects.blocked(blockArt, "cultivate", DAY),
                "blocked=" + CultivationEffects.blocked(blockArt, "cultivate", DAY));

        // 4. Many special things stack without a ceiling
        CultState stack = state(hero(5, 1, "average"));
        for (int i = 0; i < 8; i++) stack = run(stack, art("Immortal Art " + i, "Immortal-low", "none", List.of(new Mod("bp", 0.25))));
        double total = CultivationEffects.mod(stack, "bp", DAY);
        check("only his two best arts count", Math.abs(total - 0.30) < 1e-9, "8 Immortal arts give +" + Math.round(total * 100) + "% BP");

        // 5. An imitation keeps the signature of what it imitates
        Sheet poor = hero(0, 1, "average");
        CultState imit = CultivationEffects.apply(1L, state(poor), List.of(item("gift", "a beggar", "Dragon Slaying Sabre", "gear:weapon", "Heaven-low",
                List.of(new Mod("bp", 0.15)))), List.of(), DAY, "he gives it to me").state();
        String held = imit.hero().itemsOrEmpty().isEmpty() ? "-" : imit.hero().itemsOrEmpty().get(0).name();
        check("an imitation has no signature", CultivationEffects.mod(imit, "bp", DAY) == 0, held + " gives " + CultivationEffects.mod(imit, "bp", DAY));

        // 6. A signature stays on the name after he loses it, so a plain thing of that name inherits it
        CultState found = run(state(hero(1, 3, "average")), item("found", "a tomb", "Iron Sword", "gear:weapon", "Mortal-mid", List.of(new Mod("bp", 0.05))));
        CultState lost = run(found, new Effect("item", "lost", null, "Iron Sword", "gear:weapon", null, 1, "lose", null, null, null, null, null, null, null, null, null));
        CultState plain = run(lost, item("trade", "a smith", "Iron Sword", "gear:weapon", "Mortal-low", null));
        check("a plain thing of the same name has no signature", CultivationEffects.mod(plain, "bp", DAY) == 0,
                "plain market Iron Sword gives " + CultivationEffects.mod(plain, "bp", DAY));

        // 7. Same name re-gained with new mods overwrites the first one's
        CultState two = run(found, item("found", "a cave", "Iron Sword", "gear:weapon", "Mortal-mid", List.of(new Mod("heal", 0.05))));
        check("two things of one name keep their own signatures", CultivationEffects.mod(two, "bp", DAY) > 0
                && CultivationEffects.mod(two, "heal", DAY) > 0 && two.hero().itemsOrEmpty().stream().anyMatch(i -> i.name().equals("Iron Sword (II)")),
                "bp " + CultivationEffects.mod(two, "bp", DAY) + ", heal " + CultivationEffects.mod(two, "heal", DAY));

        // 8. Name case: "iron sword" vs "Iron Sword"
        CultState caseFx = run(state(hero(1, 3, "average")), item("found", "a tomb", "iron sword", "gear:weapon", "Mortal-mid", List.of(new Mod("bp", 0.05))));
        check("signature by name, any case", CultivationEffects.mod(caseFx, "bp", DAY) > 0, "" + CultivationEffects.mod(caseFx, "bp", DAY));

        // 9. A cursed thing: negative values
        CultState curse = run(state(hero(1, 3, "average")), item("found", "a tomb", "Cursed Ring", "gear:accessory", "Mortal-mid", List.of(new Mod("bp", -0.9))));
        check("a curse cuts no more than its grade", CultivationEffects.mod(curse, "bp", DAY) >= -0.05 - 1e-9, "" + CultivationEffects.mod(curse, "bp", DAY));

        // 10. Things and arts together still stop at +50%
        CultState many = stack;
        for (int i = 0; i < 6; i++) many = run(many, item("found", "an ancient tomb", "Relic " + i, "gear:accessory", "Heaven-low", List.of(new Mod("bp", 0.15))));
        check("all signatures together stop at +50%", Math.abs(CultivationEffects.mod(many, "bp", DAY) - 0.5) < 1e-9, "" + CultivationEffects.mod(many, "bp", DAY));

        // 11. A thing can still stop him (he can drop it), and dropping it frees him
        CultState cursed = run(state(hero(1, 3, "average")), item("found", "a tomb", "Soul-Binding Chain", "gear:accessory", "Mortal-mid", List.of(new Mod("block:cultivate", 1.0))));
        CultState dropped = run(cursed, new Effect("item", "lost", null, "Soul-Binding Chain", null, null, 1, "lose", null, null, null, null, null, null, null, null, null));
        check("a cursed thing stops him until he drops it", CultivationEffects.blocked(cursed, "cultivate", DAY) && !CultivationEffects.blocked(dropped, "cultivate", DAY)
                && dropped.fxOrEmpty().itemModsOrEmpty().isEmpty(), "");

        // 12. The element from the name when the report leaves it out; a plain name is none; old arts keep working
        CultState fromName = run(state(hero(1, 3, "average")), art("Frost Palm", "Mortal-high", null, List.of()));
        check("element read from the name", "ice".equals(fromName.hero().artsOrEmpty().get(0).element()), fromName.hero().artsOrEmpty().get(0).element());
        CultState plainArt = run(state(hero(1, 3, "average")), art("Basic Fist", "Mortal-low", null, List.of()));
        check("a plain name is no element", "none".equals(plainArt.hero().artsOrEmpty().get(0).element()), plainArt.hero().artsOrEmpty().get(0).element());
        check("'Moonlight' isn't light, 'Lightning' is thunder", "none".equals(CultivationRules.elementOf(null, "Moonlight Sonata Step"))
                && "thunder".equals(CultivationRules.elementOf(null, "Lightning Step")), CultivationRules.elementOf(null, "Moonlight Sonata Step"));
        check("an old art saved without element still fits", CultivationRules.elementFits(null, "genius:fire", null), "");
        check("the art line says nothing for no element", !Cultivation.artLine(plainArt.hero().artsOrEmpty().get(0), 1, plainArt.hero()).contains("none"),
                Cultivation.artLine(plainArt.hero().artsOrEmpty().get(0), 1, plainArt.hero()));

        out.forEach(System.out::println);
        List<String> bugs = out.stream().filter(l -> l.startsWith("BUG")).toList();
        org.junit.jupiter.api.Assertions.assertTrue(bugs.isEmpty(), String.join("\n", bugs));
    }
}
