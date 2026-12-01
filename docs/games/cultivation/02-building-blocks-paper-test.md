# Cultivation Life: building-blocks paper test

Dec 1, 2026 · @Afiqkyrol

Of 40 situations (this session's 11 bugs and 29 new stress cases), 34 fit the building blocks and general rules with no special case. 5 fit but need a rule decision from you, and 1 (body seizing) needs a new building block if you want it as a real mechanic. No code yet: this is the design on paper, to argue with before anything is built.

## The building blocks

Every change the story makes is written with these eight pieces. A new situation becomes a new combination of them, not new code.

| Block | What it records | Example |
| --- | --- | --- |
| Thing | A person, place, item or group (sect, clan, family, shop), with its name, other names it goes by, and labels ("Lady") that are never names | Mu Rong; the Black Lotus Cave; the Azure Mist Sect |
| Holding | How a person stands to a thing: **owns**, **manages** (for a group), **uses** (lent, rented, borrowed: from whom, until when) or **carries** (has it in hand) | Lin Feng *uses* the Black Lotus Cave, from the sect, while a member |
| Membership | A person in a group, with a rank, since a date; the group's gifts and duties | Lin Feng, core candidate of the Azure Mist Sect since Day 28 |
| Location | Where each person is, and who shares the scene | Mu Rong at North Creek; not at the ambush |
| Amount | Money, item counts, Qi, wounds; changed only by a transfer from one holder to another, each recorded once | 15 copper, Lin Feng → Bao Hu, event #e41 |
| Event | What happened, with its **kind** (happened, promised, claimed, rumoured, imagined) and **who was present** | The ambush: Lin Feng, Brother Chen, Xiao Li, the fourth disciple |
| Knowledge | Who knows what, and how: was present, was told by someone, heard a rumour | Mu Rong knows he was wounded (saw his cloak) |
| Trait | Fixed facts about a thing once the story states them (alive or dead, hair, eyes, root); changed only by an event with a cause | Mu Rong: purple hair, violet eyes |

Anything that truly fits no block is kept as a plain **note** on the thing it concerns. It reaches the narrator and is never lost, and each one is logged so we can see which notes keep recurring.

## The general rules

Eleven rules, written once on the blocks. Each case below is checked against these and nothing else.

1. **R1 Selling and giving:** only an owner can sell, give or pawn a thing. Taking what you don't own makes you its carrier, not its owner (theft).
2. **R2 Using:** entering, living in or using a thing needs owns, manages or a live **uses**. A *uses* ends when its condition ends (membership over, rent unpaid, date passed, owner asks it back), and the thing and what's in it go back to the owner.
3. **R3 Amounts move once:** every change of money, count, Qi or wound is one transfer between two holders (or the world: found, looted, used up), with one event id. Another report of the same event is the same transfer, never a second one.
4. **R4 Only what happened changes the game:** a **promise** creates something owed, a **claim** or **rumour** becomes something people believe, and something **imagined** (dream, illusion) changes nothing.
5. **R5 Knowledge comes from presence:** a person knows the events they were present for, plus what they were told on the page (a telling is itself an event, with its own listeners). Told a lie, they know the claim, not the truth.
6. **R6 Names:** a name said aloud becomes the name. A title or description stays a label. A false name is an alias marked *claimed*; the thing itself keeps its true name.
7. **R7 Life:** the dead don't act, visit or speak. "Believed dead" is knowledge, not a trait: someone "back from the dead" was missing unless an event brought them back.
8. **R8 Traits hold:** a stated trait is fixed until an event changes it, and the change keeps its cause (dyed hair, a scar). Pictures and narration both read the traits.
9. **R9 Membership:** joining, rising and leaving are events. Leaving or expulsion ends what the group lent (R2) and stops its pay and duties.
10. **R10 Granting:** a *uses* can be granted only by the owner or someone who manages the thing for its group (an elder assigning a sect cave).
11. **R11 Check each turn:** where the story's own words disagree with the blocks (the role says "core candidate" but there's no membership), a small direct question settles it, and the answer is written back.

## This session's bugs, re-run on paper

All 11 fit with no special case. Each would have been handled by a rule that already existed for everything else.

| Bug | Written as | Rules | Special case? |
| --- | --- | --- | --- |
| 15 copper paid twice (chat, then leaving) | One transfer: Lin Feng → Bao Hu, 15 copper, event #e41; the leaving report names the same event | R3 | No |
| Mu Rong knew of three kills | Ambush event, present: Lin Feng, Brother Chen, Xiao Li, fourth disciple; she isn't on it, so her knowledge lacks it | R5 | No |
| Her card stuck as "Lady" | "Lady" is a label; "Mu Rong" said aloud becomes the name | R6 | No |
| Black Lotus Cave not his | Lin Feng *uses* the cave, from the sect, while a member; Elder Han manages it for the sect | R2, R9, R10 | No |
| Sect cave would have been sellable | He doesn't own it | R1 | No |
| Squire Zhao's ten silver | Two promises with exact parties: organisers owe 10 silver to the winner; Zhao wants a guide, pay unnamed | R4 | No |
| Purple hair, blonde face | Trait hair: purple; the picture picks a face that keeps it | R8 | No |
| "Cripple Grade" root at the opening | Trait root: Heaven-grade time, held by the code, given to the narrator | R8 | No |
| Dead Yan Yue came visiting | Trait: dead | R7 | No |
| Sect join never recorded | The role text says core candidate, the blocks have no membership: the check asks and writes it | R9, R11 | No |
| "Learned" a manual he only received | The manual moved to him (R3); learning is a separate event that needs study | R3, R4 | No |

## Stress test: 29 situations today's code can't handle

23 fit cleanly. 5 fit the blocks but leave a rule for you to decide (marked **decide**). 1 doesn't fit (marked **gap**).

| Situation | Written as | Rules | Verdict |
| --- | --- | --- | --- |
| A family adopts him | Membership: the Wang family, adopted son; *uses* a room in their house while a member | R2, R9 | Fits |
| He marries | Membership in a new household; whether purses merge is not a translation question | R9 | **Decide** |
| A companion robs him and flees | Transfer happened: she *carries* his things, he still owns them; he knows if he saw it | R1, R5 | Fits |
| He rents an inn room | *Uses* from the innkeeper while paid to a date; a promise to pay each week | R2, R4 | Fits |
| He borrows a sword | *Uses* from its owner until returned; can't sell it | R1, R2 | Fits |
| The borrowed sword breaks | Event: the sword's trait becomes broken; whether he owes for it is a rule choice | R8 | **Decide** |
| He steals a pill from a shop | He *carries* it; the shop still owns it; the clerk knows only if present | R1, R5 | Fits |
| He sells stolen goods to a fence | R1 forbids selling what you don't own, but fences exist | R1 | **Decide** |
| He pawns his bow | Transfer to the pawnshop + a promise: back for 50 copper by Day 40, else the shop owns it | R3, R4 | Fits |
| He borrows 2 silver and doesn't pay | A promise owed, with a due date; overdue is flagged; what the lender does is story | R4 | **Decide** (any penalty) |
| He and a friend buy a house together | Two owners; whether one can sell without the other | R1 | **Decide** |
| He's expelled from the sect | Membership ends: the cave goes back, stipend stops | R2, R9 | Fits |
| A woman gives a false name | Alias marked claimed; her true name stays hidden until told | R6 | Fits |
| He disguises himself | Event: his looks change, cause disguise, until removed; people know only the stranger | R5, R8 | Fits |
| His "dead" master returns | The master was missing; knowledge of the death is corrected | R7 | Fits |
| He dreams he gets a pill | Event kind imagined: nothing changes | R4 | Fits |
| An NPC says he's the sect master's son (a lie) | Claim; people who heard believe it; the truth is unchanged | R4, R5 | Fits |
| Someone promises to pay tomorrow and doesn't | A promise owed, overdue on Day+1; no money moves | R4 | Fits |
| A dying hermit gives him his cave | Transfer: he owns it | R1, R3 | Fits |
| He finds a treasure in an empty ruin | Owns it (no owner) | R3 | Fits |
| He takes a treasure from someone's vault | *Carries* it; the owner still owns it | R1 | Fits |
| The sect's monthly stipend | A membership gift, paid each month while a member | R9 | Fits |
| He becomes an elder and assigns a cave to his disciple | He manages it for the sect, so he can grant *uses* | R10 | Fits |
| Three years of closed-door cultivation | The clock moves; events and ages follow | — | Fits |
| He and a rival become sworn brothers | Membership in a two-person brotherhood, with its bond | R9 | Fits |
| He tells A a secret; A tells B | Two telling events; B knows it, told by A | R5 | Fits |
| A bet: "If I win, your sword is mine" | Conditional promise; the duel's outcome triggers the transfer | R3, R4 | Fits |
| A companion keeps his hut while he travels | She *uses* it, from him, while he allows | R2 | Fits |
| A demon seizes his companion's body | One body, a different mind: the blocks treat a thing as one person | — | **Gap** |

## What didn't fit: rule decisions for you, and the one real gap

The 5 decisions are game rules, not translation problems: the blocks already record each situation correctly, and only the consequence is open. Each needs one answer from you, once.

| Question | Decided (1 Dec) |
| --- | --- |
| Does marriage merge purses and property? | No: each keeps their own; gifts between them are ordinary transfers |
| Does he owe for a borrowed thing he breaks? | Yes: a debt of its value to the owner, who may forgive it in the story |
| Can he sell stolen goods? | Yes, anywhere at full price, like his own; but the victim keeps a claim, and if they see it or learn who took it the story can react |
| What happens when a debt is overdue? | Nothing automatic: the lender's feeling drops and the narrator is told it's overdue |
| Can one co-owner sell a shared place? | No: a sale needs both owners' agreement in the story |
| Body seizing | A note the narrator sees, until a story needs it as a mechanic |
| Rollout | All at once as a new mode, tested on new stories; the current mode stays until the new one replaces it |

**The gap: body seizing.** A demon or old master taking over a body is common in xianxia, and the blocks assume one thing is one person. On paper it works as a note ("Li Wei's body is held by the Blood Demon"), which the narrator sees. As a real mechanic it would need a new block: **body** apart from **mind**, so traits and holdings follow the right one. My suggestion: notes only, until a story actually needs it.

## What the building blocks don't fix on their own

The blocks remove the endless special cases. They don't make the AI read the story better, and the replay on 1 Dec showed reading is where errors come from. Three risks remain, each with its own guard.

| Risk | Why the blocks alone don't solve it | Guard |
| --- | --- | --- |
| The reader misses or invents a change | The replay: the same model and input dropped the sect join in 7 of 12 runs, and once recorded "learned" for a manual only received | Two reads (the narrator's own change lines plus the memory step), applied where they agree and asked about where they don't; then the check each turn (R11) |
| The same event reported twice isn't recognised as the same | R3 needs both reports to name one event id; a report that doesn't name it looks new | The code matches unnamed reports against the stay's events by parties, amount and time, and keeps the first |
| The narrator writes what a person couldn't know | R5 tells it who knows what, but the replay still leaked the kills in 1 of 3 runs | The knowledge list goes to the narrator per person, built by code; a check flags a line that names an event the speaker wasn't present for |

Every bug found from here on is kept as a captured turn with what should have happened. All saved turns are replayed before any change ships, and the accuracy number must not drop.
