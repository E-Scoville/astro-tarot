package com.astrotarot.engine.data

import com.astrotarot.engine.domain.model.*

/**
 * The 78 cards. Each meaning is written to be read aloud to someone: one or two plain
 * sentences, not a list of keywords, that make sense in any position of any spread.
 */
val FULL_DECK: List<TarotCard> = buildList {

    // ==================== MAJOR ARCANA (22) ====================

    add(TarotCard("The Fool", ArcanaType.MAJOR,
        associatedBody = CelestialBody.URANUS,
        baseDescription = "A beginning you can't fully plan for. Step out lightly, with trust, and learn the road by walking it.",
        reversedDescription = "A leap taken without looking, or one put off out of fear. Ask which it is before you move."))

    add(TarotCard("The Magician", ArcanaType.MAJOR,
        associatedBody = CelestialBody.MERCURY,
        baseDescription = "You already have the tools you need. Focus your will on one thing and it starts to become real.",
        reversedDescription = "Skill going to waste, or being used to mislead. Look closely at what is promised, by others and by you."))

    add(TarotCard("The High Priestess", ArcanaType.MAJOR,
        associatedBody = CelestialBody.MOON,
        baseDescription = "Something is known quietly before it can be explained. Be still, and listen to what you already sense.",
        reversedDescription = "You have been talking over your own intuition. Something is hidden, perhaps because you have not wanted to look."))

    add(TarotCard("The Empress", ArcanaType.MAJOR,
        associatedBody = CelestialBody.VENUS,
        baseDescription = "Growth, warmth and plenty. What you tend with patience and affection is ready to flourish.",
        reversedDescription = "Care has become smothering, or has run dry. Something creative is stuck until you look after yourself too."))

    add(TarotCard("The Emperor", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.ARIES,
        baseDescription = "Structure that holds. Clear rules, steady leadership and firm boundaries give things room to last.",
        reversedDescription = "Control gripped too tightly. Rules have hardened into rigidity, or someone's authority has turned into force."))

    add(TarotCard("The Hierophant", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.TAURUS,
        baseDescription = "Wisdom handed down. A teacher, a tradition or a shared practice has something worth learning.",
        reversedDescription = "The accepted way no longer fits. You may need to question the rule and find what you believe yourself."))

    add(TarotCard("The Lovers", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.GEMINI,
        baseDescription = "A bond, or a choice made from the heart. What matters is whether it agrees with what you truly value.",
        reversedDescription = "Two things that ought to agree do not. A choice is being avoided, or made against your own values."))

    add(TarotCard("The Chariot", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.CANCER,
        baseDescription = "Victory through will. Opposing forces pull together when you hold the reins and know where you are headed.",
        reversedDescription = "Plenty of force and no clear direction. Pushing harder won't help until you decide where you are going."))

    add(TarotCard("Strength", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.LEO,
        baseDescription = "Quiet courage. Patience and kindness will tame what force could not.",
        reversedDescription = "Doubt has worn your confidence thin, or a raw feeling has slipped its leash. Be gentle with yourself first."))

    add(TarotCard("The Hermit", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.VIRGO,
        baseDescription = "Time alone, taken on purpose. Step back from the noise, and your own light is enough to see by.",
        reversedDescription = "Solitude has turned into loneliness, or into hiding. It may be time to let someone in."))

    add(TarotCard("Wheel of Fortune", ArcanaType.MAJOR,
        associatedBody = CelestialBody.JUPITER,
        baseDescription = "The wheel turns. Luck and circumstance are shifting, and a new chapter comes round whether you push or not.",
        reversedDescription = "A run of poor luck, or a pattern that keeps repeating. You can't stop the wheel, but you can stop fighting it."))

    add(TarotCard("Justice", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.LIBRA,
        baseDescription = "Truth and fair consequence. Look at the facts plainly, and let what is right decide the matter.",
        reversedDescription = "Something is out of balance: a blind spot, a half-truth, or a debt nobody has owned up to."))

    add(TarotCard("The Hanged Man", ArcanaType.MAJOR,
        associatedBody = CelestialBody.NEPTUNE,
        baseDescription = "A pause that shows you something. Let go of forcing it, and the view from here changes.",
        reversedDescription = "Waiting that has gone stale. You may be putting off a choice, or making a sacrifice that serves no one."))

    add(TarotCard("Death", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.SCORPIO,
        baseDescription = "An ending that clears the ground. Something has finished, and letting it go makes room for what comes next.",
        reversedDescription = "Holding on to what is already over. The change is only delayed, and the delay is the painful part."))

    add(TarotCard("Temperance", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.SAGITTARIUS,
        baseDescription = "The middle way. Mix a little of each, take your time, and things find their balance.",
        reversedDescription = "Too much of one thing. Life has tipped out of balance and wants a small, steady correction."))

    add(TarotCard("The Devil", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.CAPRICORN,
        baseDescription = "A chain you could take off. A habit, a craving or a fear has more hold on you than it deserves.",
        reversedDescription = "You have started to see the chain for what it is. It isn't broken yet, but it is looser than it was."))

    add(TarotCard("The Tower", ArcanaType.MAJOR,
        associatedBody = CelestialBody.MARS,
        baseDescription = "Sudden upheaval. What was built on a false footing comes down, and the truth is left standing.",
        reversedDescription = "A shake-up you sense coming, or one you only just avoided. The weak foundation still needs looking at."))

    add(TarotCard("The Star", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.AQUARIUS,
        baseDescription = "Hope after a hard stretch. Healing is under way, and you can trust the light ahead.",
        reversedDescription = "Hope feels far off. The light has not gone out, though you may have stopped looking up."))

    add(TarotCard("The Moon", ArcanaType.MAJOR,
        associatedSign = ZodiacSign.PISCES,
        baseDescription = "Not everything is as it appears. Fear and imagination fill in the dark, so go slowly until morning.",
        reversedDescription = "The fog begins to thin. A fear or a confusion you have carried quietly is asking to be named."))

    add(TarotCard("The Sun", ArcanaType.MAJOR,
        associatedBody = CelestialBody.SUN,
        baseDescription = "Joy in plain daylight. Warmth, success and a simple gladness at being alive.",
        reversedDescription = "The warmth is there, but something stands in its light. Let yourself enjoy a good thing without qualifying it."))

    add(TarotCard("Judgement", ArcanaType.MAJOR,
        associatedBody = CelestialBody.PLUTO,
        baseDescription = "A call to wake up. Look honestly at what has been, forgive it, and answer what is being asked of you now.",
        reversedDescription = "Self-doubt drowns out the call. You are judging yourself too harshly, or pretending not to hear."))

    add(TarotCard("The World", ArcanaType.MAJOR,
        associatedBody = CelestialBody.SATURN,
        baseDescription = "Completion. A long journey comes full circle, and you can see the whole of what you have made.",
        reversedDescription = "Nearly there. One loose end stands between you and being finished."))

    // ==================== ACES (4) ====================

    add(TarotCard("Ace of Wands", ArcanaType.MINOR_ACE, suit = Suit.WANDS,
        baseDescription = "A spark. An idea or a desire arrives with energy behind it, so act while it is warm.",
        reversedDescription = "The spark won't catch. The timing is off, or the idea has not yet found what it is for."))

    add(TarotCard("Ace of Cups", ArcanaType.MINOR_ACE, suit = Suit.CUPS,
        baseDescription = "The heart opens. New love, tenderness or feeling is being offered, and there is plenty of it.",
        reversedDescription = "Feeling held back or poured out until nothing is left. Fill your own cup before you offer it."))

    add(TarotCard("Ace of Swords", ArcanaType.MINOR_ACE, suit = Suit.SWORDS,
        baseDescription = "A clean cut through confusion. Something you have half-known becomes plain enough to say aloud.",
        reversedDescription = "The mind is clouded, or a truth is being used as a weapon. Wait until you can think clearly."))

    add(TarotCard("Ace of Pentacles", ArcanaType.MINOR_ACE, suit = Suit.PENTACLES,
        baseDescription = "A solid beginning. A real opportunity in work, money or health is within reach, and it can grow.",
        reversedDescription = "An opening missed, or built on poor planning. Check the ground before you plant."))

    // ==================== WANDS 2–10 ====================

    add(TarotCard("Two of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.ARIES,
        longitudeRangeStart = 0.0, longitudeRangeEnd = 10.0,
        baseDescription = "The world in your hand. You have made a start, and now you decide how far you want to go.",
        reversedDescription = "Staying with what is familiar because the unknown looks too large. A plan would make it smaller."))

    add(TarotCard("Three of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.SUN, associatedSign = ZodiacSign.ARIES,
        longitudeRangeStart = 10.0, longitudeRangeEnd = 20.0,
        baseDescription = "Your ships are on their way. Early effort is starting to pay off, so look further ahead.",
        reversedDescription = "Delays, or plans kept too small to be worth the wait. Something you expected is late."))

    add(TarotCard("Four of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.VENUS, associatedSign = ZodiacSign.ARIES,
        longitudeRangeStart = 20.0, longitudeRangeEnd = 30.0,
        baseDescription = "A happy gathering. Home, welcome and a milestone worth celebrating with others.",
        reversedDescription = "Something at home feels unsettled, or a celebration rings hollow. Belonging needs some repair."))

    add(TarotCard("Five of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.SATURN, associatedSign = ZodiacSign.LEO,
        longitudeRangeStart = 120.0, longitudeRangeEnd = 130.0,
        baseDescription = "Everyone talking at once. Friendly rivalry or petty conflict, with real energy in it if someone takes the lead.",
        reversedDescription = "A quarrel avoided rather than settled. The argument has moved inside, where it is harder to win."))

    add(TarotCard("Six of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.JUPITER, associatedSign = ZodiacSign.LEO,
        longitudeRangeStart = 130.0, longitudeRangeEnd = 140.0,
        baseDescription = "Recognition. You did well, people noticed, and you may enjoy it.",
        reversedDescription = "Success nobody saw, or praise that has gone to someone's head. Know your worth without the applause."))

    add(TarotCard("Seven of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.LEO,
        longitudeRangeStart = 140.0, longitudeRangeEnd = 150.0,
        baseDescription = "Holding your ground. You are challenged from several sides, and your position is worth defending.",
        reversedDescription = "Worn out from defending yourself. Not every hill needs holding."))

    add(TarotCard("Eight of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.MERCURY, associatedSign = ZodiacSign.SAGITTARIUS,
        longitudeRangeStart = 240.0, longitudeRangeEnd = 250.0,
        baseDescription = "Everything moves at once. News, travel and quick progress, so be ready to respond.",
        reversedDescription = "Crossed messages and stalled plans. Slow down enough to aim before you send."))

    add(TarotCard("Nine of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.MOON, associatedSign = ZodiacSign.SAGITTARIUS,
        longitudeRangeStart = 250.0, longitudeRangeEnd = 260.0,
        baseDescription = "Tired but still standing. You have come through a lot, and one more effort will see it done.",
        reversedDescription = "On guard for so long that everything looks like a threat. Rest, or let someone help."))

    add(TarotCard("Ten of Wands", ArcanaType.MINOR_NUMBERED, suit = Suit.WANDS,
        associatedBody = CelestialBody.SATURN, associatedSign = ZodiacSign.SAGITTARIUS,
        longitudeRangeStart = 260.0, longitudeRangeEnd = 270.0,
        baseDescription = "Too much to carry. You took all of it on, and the end is close, but the load is heavy.",
        reversedDescription = "The burden has become unbearable, or you are finally setting it down. Not all of it was yours."))

    // ==================== CUPS 2–10 ====================

    add(TarotCard("Two of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.VENUS, associatedSign = ZodiacSign.CANCER,
        longitudeRangeStart = 90.0, longitudeRangeEnd = 100.0,
        baseDescription = "A true meeting of two people. Affection, respect and an equal exchange.",
        reversedDescription = "A bond has slipped out of balance. One gives more, or something between you has gone unsaid."))

    add(TarotCard("Three of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.MERCURY, associatedSign = ZodiacSign.CANCER,
        longitudeRangeStart = 100.0, longitudeRangeEnd = 110.0,
        baseDescription = "Friends, laughter and shared good news. Let yourself be glad in company.",
        reversedDescription = "Too much merrymaking, or being left out of it. Gossip may have soured a friendship."))

    add(TarotCard("Four of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.MOON, associatedSign = ZodiacSign.CANCER,
        longitudeRangeStart = 110.0, longitudeRangeEnd = 120.0,
        baseDescription = "Nothing on offer appeals. You are turned inward, and may be overlooking a gift held out to you.",
        reversedDescription = "Interest is stirring again. You are starting to notice what you had waved away."))

    add(TarotCard("Five of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.SCORPIO,
        longitudeRangeStart = 210.0, longitudeRangeEnd = 220.0,
        baseDescription = "Grief for what was spilled. The loss is real, and two cups still stand behind you.",
        reversedDescription = "The turn toward acceptance. You can carry the sadness and still pick up what is left."))

    add(TarotCard("Six of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.SUN, associatedSign = ZodiacSign.SCORPIO,
        longitudeRangeStart = 220.0, longitudeRangeEnd = 230.0,
        baseDescription = "A sweetness from the past. An old friend, a childhood place or a simple kindness returns.",
        reversedDescription = "Living in a rosier yesterday. The past was kind, but it can't be moved back into."))

    add(TarotCard("Seven of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.VENUS, associatedSign = ZodiacSign.SCORPIO,
        longitudeRangeStart = 230.0, longitudeRangeEnd = 240.0,
        baseDescription = "Many tempting choices, and some of them are smoke. Dream freely, then ask which one is real.",
        reversedDescription = "The daydream clears. One option begins to matter more than the rest."))

    add(TarotCard("Eight of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.SATURN, associatedSign = ZodiacSign.PISCES,
        longitudeRangeStart = 330.0, longitudeRangeEnd = 340.0,
        baseDescription = "Walking away from something that no longer feeds you. It is hard, and it is right.",
        reversedDescription = "Torn between leaving and staying. You may be lingering out of fear, or drifting without a reason."))

    add(TarotCard("Nine of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.JUPITER, associatedSign = ZodiacSign.PISCES,
        longitudeRangeStart = 340.0, longitudeRangeEnd = 350.0,
        baseDescription = "A wish granted. Contentment, comfort and pleasure in what you have.",
        reversedDescription = "You have what you wanted, and it doesn't quite satisfy. Ask what the wish was really for."))

    add(TarotCard("Ten of Cups", ArcanaType.MINOR_NUMBERED, suit = Suit.CUPS,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.PISCES,
        longitudeRangeStart = 350.0, longitudeRangeEnd = 360.0,
        baseDescription = "Lasting happiness, shared. A home or a family, of any kind, at peace.",
        reversedDescription = "The picture looks perfect and doesn't feel it. Old strains between people you love want attention."))

    // ==================== SWORDS 2–10 ====================

    add(TarotCard("Two of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.MOON, associatedSign = ZodiacSign.LIBRA,
        longitudeRangeStart = 180.0, longitudeRangeEnd = 190.0,
        baseDescription = "Eyes covered, choice postponed. Two options weigh the same, and part of you would rather not look.",
        reversedDescription = "The stalemate breaks. A truth can no longer be avoided, and a decision follows."))

    add(TarotCard("Three of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.SATURN, associatedSign = ZodiacSign.LIBRA,
        longitudeRangeStart = 190.0, longitudeRangeEnd = 200.0,
        baseDescription = "Heartbreak, or words that cut. It hurts because it mattered, so let it hurt cleanly.",
        reversedDescription = "Pain you have kept to yourself. Healing has begun, slowly and mostly out of sight."))

    add(TarotCard("Four of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.JUPITER, associatedSign = ZodiacSign.LIBRA,
        longitudeRangeStart = 200.0, longitudeRangeEnd = 210.0,
        baseDescription = "Rest. Lay down your weapons and recover before you do anything else.",
        reversedDescription = "Exhausted and still going, or pulled back into the fray too soon. The rest you skipped is catching up."))

    add(TarotCard("Five of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.VENUS, associatedSign = ZodiacSign.AQUARIUS,
        longitudeRangeStart = 300.0, longitudeRangeEnd = 310.0,
        baseDescription = "A win that costs too much. Someone walks away with the swords, and nobody feels good about it.",
        reversedDescription = "The fight is over, and what remains is whether to make peace. An apology would go a long way."))

    add(TarotCard("Six of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.MERCURY, associatedSign = ZodiacSign.AQUARIUS,
        longitudeRangeStart = 310.0, longitudeRangeEnd = 320.0,
        baseDescription = "Leaving rough water for calmer shores. The passage is quiet and a little sad, but it is the right way.",
        reversedDescription = "Trying to move on with the same baggage aboard. Something is still unfinished back there."))

    add(TarotCard("Seven of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.MOON, associatedSign = ZodiacSign.AQUARIUS,
        longitudeRangeStart = 320.0, longitudeRangeEnd = 330.0,
        baseDescription = "Something is being done on the quiet. A clever plan, a half-truth or a secret, perhaps your own.",
        reversedDescription = "The secret comes out. Owning up is easier than being found out."))

    add(TarotCard("Eight of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.JUPITER, associatedSign = ZodiacSign.GEMINI,
        longitudeRangeStart = 60.0, longitudeRangeEnd = 70.0,
        baseDescription = "You feel trapped, though the bindings are loose. The way out begins with looking.",
        reversedDescription = "You have seen the gap between the swords. You haven't stepped through yet, but you could."))

    add(TarotCard("Nine of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.GEMINI,
        longitudeRangeStart = 70.0, longitudeRangeEnd = 80.0,
        baseDescription = "Three in the morning, and the worry won't let go. It is heavier in the dark than it will be by day.",
        reversedDescription = "The worst of the worry is easing, or has been kept too private. Say it aloud to someone."))

    add(TarotCard("Ten of Swords", ArcanaType.MINOR_NUMBERED, suit = Suit.SWORDS,
        associatedBody = CelestialBody.SUN, associatedSign = ZodiacSign.GEMINI,
        longitudeRangeStart = 80.0, longitudeRangeEnd = 90.0,
        baseDescription = "Rock bottom, and an ending with no doubt in it. It can't get worse from here, and dawn is behind it.",
        reversedDescription = "Getting back up. The recovery is real, provided you let the finished thing be finished."))

    // ==================== PENTACLES 2–10 ====================

    add(TarotCard("Two of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.JUPITER, associatedSign = ZodiacSign.CAPRICORN,
        longitudeRangeStart = 270.0, longitudeRangeEnd = 280.0,
        baseDescription = "Keeping several things in the air. You are managing, as long as you stay light on your feet.",
        reversedDescription = "One ball too many. Something will drop unless you choose to put it down."))

    add(TarotCard("Three of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.MARS, associatedSign = ZodiacSign.CAPRICORN,
        longitudeRangeStart = 280.0, longitudeRangeEnd = 290.0,
        baseDescription = "Good work, made together. Each person's skill counts, and the result is better for it.",
        reversedDescription = "People working past each other. The plan, or the credit, needs to be talked through."))

    add(TarotCard("Four of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.SUN, associatedSign = ZodiacSign.CAPRICORN,
        longitudeRangeStart = 290.0, longitudeRangeEnd = 300.0,
        baseDescription = "Holding on tightly to what you have. It keeps you safe, and it keeps your hands full.",
        reversedDescription = "Loosening the grip. That may be generosity at last, or money slipping away."))

    add(TarotCard("Five of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.MERCURY, associatedSign = ZodiacSign.TAURUS,
        longitudeRangeStart = 30.0, longitudeRangeEnd = 40.0,
        baseDescription = "A hard, cold stretch. Money, health or belonging feels thin, and help is nearer than it looks.",
        reversedDescription = "Coming in from the cold. Things are improving, though the feeling of lack may take longer to fade."))

    add(TarotCard("Six of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.MOON, associatedSign = ZodiacSign.TAURUS,
        longitudeRangeStart = 40.0, longitudeRangeEnd = 50.0,
        baseDescription = "Giving and receiving in fair measure. Help is offered, and it does good on both sides.",
        reversedDescription = "A gift with strings attached. Look at who holds the scales, and what is expected in return."))

    add(TarotCard("Seven of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.SATURN, associatedSign = ZodiacSign.TAURUS,
        longitudeRangeStart = 50.0, longitudeRangeEnd = 60.0,
        baseDescription = "The crop is growing and you can't hurry it. Pause, look at what your effort has made, and wait.",
        reversedDescription = "Impatience, or work poured into something that won't repay it. Consider planting elsewhere."))

    add(TarotCard("Eight of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.SUN, associatedSign = ZodiacSign.VIRGO,
        longitudeRangeStart = 150.0, longitudeRangeEnd = 160.0,
        baseDescription = "Practice. Steady, careful effort is making you good at this.",
        reversedDescription = "Polishing past the point of use, or going through the motions. Remember why you wanted to learn it."))

    add(TarotCard("Nine of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.VENUS, associatedSign = ZodiacSign.VIRGO,
        longitudeRangeStart = 160.0, longitudeRangeEnd = 170.0,
        baseDescription = "Comfort you earned yourself. Enjoy the garden, and your own good company in it.",
        reversedDescription = "The comfort looks better than it feels, or costs more than you can afford. Your worth isn't what you own."))

    add(TarotCard("Ten of Pentacles", ArcanaType.MINOR_NUMBERED, suit = Suit.PENTACLES,
        associatedBody = CelestialBody.MERCURY, associatedSign = ZodiacSign.VIRGO,
        longitudeRangeStart = 170.0, longitudeRangeEnd = 180.0,
        baseDescription = "Something built to last. Family, home and security that outlive a single season.",
        reversedDescription = "Strain over money or family, or a foundation less solid than it seemed. Think in years, not weeks."))

    // ==================== PAGES (4) ====================

    add(TarotCard("Page of Wands", ArcanaType.MINOR_COURT, suit = Suit.WANDS,
        baseDescription = "A bright, restless curiosity. Good news or a new enthusiasm wants to be followed.",
        reversedDescription = "Lots of excitement and no follow-through. Pick one idea and give it a week."))

    add(TarotCard("Page of Cups", ArcanaType.MINOR_COURT, suit = Suit.CUPS,
        baseDescription = "A gentle surprise. A tender message or a strange, lovely idea arrives, so take it seriously.",
        reversedDescription = "Feelings that are easily bruised, or a creative streak kept hidden. Be kind to the part of you that is still learning."))

    add(TarotCard("Page of Swords", ArcanaType.MINOR_COURT, suit = Suit.SWORDS,
        baseDescription = "A quick, questioning mind. Ask, watch and speak up, but check your facts.",
        reversedDescription = "Talk without substance. Gossip, cleverness or haste is getting ahead of the truth."))

    add(TarotCard("Page of Pentacles", ArcanaType.MINOR_COURT, suit = Suit.PENTACLES,
        baseDescription = "The keen student. A practical new start, and the patience to learn it properly.",
        reversedDescription = "Good intentions that never get past the planning. Take the first small, dull step."))

    // ==================== KNIGHTS (4) ====================
    // 20° of sign to 20° of next sign

    add(TarotCard("Knight of Wands", ArcanaType.MINOR_COURT, suit = Suit.WANDS,
        longitudeRangeStart = 230.0, longitudeRangeEnd = 260.0, // 20° Scorpio → 20° Sagittarius
        baseDescription = "Full gallop. Passion and daring carry you forward, and it is thrilling to be near.",
        reversedDescription = "All flame and no steering. Haste, temper or scattered effort is burning up what you built."))

    add(TarotCard("Knight of Cups", ArcanaType.MINOR_COURT, suit = Suit.CUPS,
        longitudeRangeStart = 320.0, longitudeRangeEnd = 350.0, // 20° Aquarius → 20° Pisces
        baseDescription = "The romantic, holding out an offer. Follow your heart, and let it be a little poetic.",
        reversedDescription = "The dream and the person don't match. Moods, or promises made in a glow, may disappoint."))

    add(TarotCard("Knight of Swords", ArcanaType.MINOR_COURT, suit = Suit.SWORDS,
        longitudeRangeStart = 50.0, longitudeRangeEnd = 80.0, // 20° Taurus → 20° Gemini
        baseDescription = "Straight at it. Sharp, fast and certain, which is useful when something needs saying now.",
        reversedDescription = "Charging in with harsh words. Being quick isn't the same as being right."))

    add(TarotCard("Knight of Pentacles", ArcanaType.MINOR_COURT, suit = Suit.PENTACLES,
        longitudeRangeStart = 140.0, longitudeRangeEnd = 170.0, // 20° Leo → 20° Virgo
        baseDescription = "Slow, steady and reliable. The work isn't glamorous, but it will be done and done well.",
        reversedDescription = "Stuck in the routine, or too stubborn to change it. Steady has become still."))

    // ==================== QUEENS (4) ====================

    add(TarotCard("Queen of Wands", ArcanaType.MINOR_COURT, suit = Suit.WANDS,
        longitudeRangeStart = 350.0, longitudeRangeEnd = 20.0, // 20° Pisces → 20° Aries (wraps 0°)
        baseDescription = "Warm, bold and sure of herself. Take up your space, and others will gather round it.",
        reversedDescription = "Confidence has soured into jealousy or temper. Something has made you doubt your own shine."))

    add(TarotCard("Queen of Cups", ArcanaType.MINOR_COURT, suit = Suit.CUPS,
        longitudeRangeStart = 80.0, longitudeRangeEnd = 110.0, // 20° Gemini → 20° Cancer
        baseDescription = "Deep kindness and a calm heart. Feel what is there, and hold it without drowning in it.",
        reversedDescription = "Giving until you resent it, or being swept along by other people's feelings. Mind where you end and they begin."))

    add(TarotCard("Queen of Swords", ArcanaType.MINOR_COURT, suit = Suit.SWORDS,
        longitudeRangeStart = 170.0, longitudeRangeEnd = 200.0, // 20° Virgo → 20° Libra
        baseDescription = "Clear-eyed and honest. She has known sorrow, and it taught her to say what is true.",
        reversedDescription = "Coldness or bitterness, and words used to wound. The boundary has turned into a wall."))

    add(TarotCard("Queen of Pentacles", ArcanaType.MINOR_COURT, suit = Suit.PENTACLES,
        longitudeRangeStart = 260.0, longitudeRangeEnd = 290.0, // 20° Sagittarius → 20° Capricorn
        baseDescription = "Practical care. She feeds people, keeps things running, and makes a home wherever she is.",
        reversedDescription = "Work and home are pulling against each other. You look after everyone, and your own needs come last."))

    // ==================== KINGS (4) ====================

    add(TarotCard("King of Wands", ArcanaType.MINOR_COURT, suit = Suit.WANDS,
        longitudeRangeStart = 110.0, longitudeRangeEnd = 140.0, // 20° Cancer → 20° Leo
        baseDescription = "A born leader with a vision. Set the direction, and people will want to follow.",
        reversedDescription = "A leader who won't listen. Big plans, short temper, and other people left to do the work."))

    add(TarotCard("King of Cups", ArcanaType.MINOR_COURT, suit = Suit.CUPS,
        longitudeRangeStart = 200.0, longitudeRangeEnd = 230.0, // 20° Libra → 20° Scorpio
        baseDescription = "Steady in deep water. He feels everything and is ruled by none of it.",
        reversedDescription = "Feelings pushed down until they leak out as moods or manipulation. The calm is only on the surface."))

    add(TarotCard("King of Swords", ArcanaType.MINOR_COURT, suit = Suit.SWORDS,
        longitudeRangeStart = 290.0, longitudeRangeEnd = 320.0, // 20° Capricorn → 20° Aquarius
        baseDescription = "Clear judgment and high standards. Decide by reason, and say it plainly.",
        reversedDescription = "Cleverness used to control. Being right has mattered more than being fair."))

    add(TarotCard("King of Pentacles", ArcanaType.MINOR_COURT, suit = Suit.PENTACLES,
        longitudeRangeStart = 20.0, longitudeRangeEnd = 50.0, // 20° Aries → 20° Taurus
        baseDescription = "Prosperity handled well. Generous, dependable, and proud of what he has built.",
        reversedDescription = "Money or status has become the whole point. Something is being run by greed, or not run at all."))
}
