package app.teil.domain

object SampleHousehold {
  const val MIKA_ID = "mika"
  const val JO_ID = "jo"

  private val kettle = Chore(
    id = "chore-kettle",
    name = "Descale the kettle",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.KETTLE,
    weight = WeightSize.MEDIUM,
    estimatedMinutes = 10,
    intervalDays = 30,
    personalCost = CostReaction.EASY,
    steps = listOf(
      Step("s1", "Add citric acid and fill halfway"),
      Step("s2", "Boil once, then let sit ten minutes"),
      Step("s3", "Rinse twice with fresh water"),
    ),
  )

  private val dentist = Chore(
    id = "chore-dentist",
    name = "Book the dentist",
    kind = ChoreKind.COGNITIVE,
    pictogram = ChorePictogram.DENTIST,
    weight = WeightSize.MEDIUM,
    estimatedMinutes = 15,
    isAsNeeded = true,
    personalCost = CostReaction.DRAINING,
  )

  private val plants = Chore(
    id = "chore-plants",
    name = "Water the plants",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.PLANTS,
    weight = WeightSize.SMALL,
    estimatedMinutes = 5,
    intervalDays = 4,
    personalCost = CostReaction.EASY,
    steps = listOf(
      Step("p1", "Check soil in living room"),
      Step("p2", "Water balcony herbs"),
    ),
  )

  private val keepTidy = Chore(
    id = "chore-keep-teil-tidy",
    name = "Keep Teil tidy",
    kind = ChoreKind.COGNITIVE,
    pictogram = ChorePictogram.KEEP_TIDY,
    weight = WeightSize.SMALL,
    estimatedMinutes = 10,
    intervalDays = 14,
    personalCost = CostReaction.OKAY,
    steps = listOf(
      Step("kt1", "Check any paused intervals"),
      Step("kt2", "Retire chores you no longer do"),
    ),
  )

  private val sortMail = Chore(
    id = "chore-mail",
    name = "Sort the post",
    kind = ChoreKind.COGNITIVE,
    pictogram = ChorePictogram.MAIL,
    weight = WeightSize.MEDIUM,
    estimatedMinutes = 12,
    intervalDays = 7,
    personalCost = CostReaction.OKAY,
  )

  private val dishes = Chore(
    id = "chore-dishes",
    name = "Unload the dishwasher",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.DISHES,
    weight = WeightSize.SMALL,
    estimatedMinutes = 6,
    intervalDays = 2,
    personalCost = CostReaction.EASY,
  )

  private val laundry = Chore(
    id = "chore-laundry",
    name = "Fold clean laundry",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.LAUNDRY,
    weight = WeightSize.MEDIUM,
    estimatedMinutes = 15,
    intervalDays = 4,
    personalCost = CostReaction.OKAY,
  )

  private val groceries = Chore(
    id = "chore-groceries",
    name = "Pick up groceries",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.GROCERIES,
    weight = WeightSize.LARGE,
    estimatedMinutes = 35,
    intervalDays = 7,
    personalCost = CostReaction.OKAY,
  )

  private val drain = Chore(
    id = "chore-drain",
    name = "Clear the sink drain",
    kind = ChoreKind.PHYSICAL,
    pictogram = ChorePictogram.BIN,
    weight = WeightSize.MEDIUM,
    estimatedMinutes = 10,
    intervalDays = 30,
    personalCost = CostReaction.OKAY,
  )

  private val insurerCall = Chore(
    id = "chore-insurer",
    name = "Call the insurer",
    kind = ChoreKind.COGNITIVE,
    pictogram = ChorePictogram.MAIL,
    weight = WeightSize.LARGE,
    estimatedMinutes = 20,
    isAsNeeded = true,
    personalCost = CostReaction.DRAINING,
  )

  val initial = HouseholdState(
    householdName = "Mika & Jo",
    currentMemberId = MIKA_ID,
    members = listOf(
      Member(
        id = MIKA_ID,
        name = "Mika",
        colorSlot = MemberColorSlot.ORANGE,
        capacity = CapacityLevel.FULL,
        daysInCurrentCapacity = 2,
        agreedShare = 0.5f,
        hardLimitChoreIds = setOf(insurerCall.id),
      ),
      Member(
        id = JO_ID,
        name = "Jo",
        colorSlot = MemberColorSlot.LILAC,
        capacity = CapacityLevel.FULL,
        daysInCurrentCapacity = 5,
        agreedShare = 0.5f,
        hardLimitChoreIds = setOf(drain.id),
      ),
    ),
    chores = listOf(kettle, dentist, plants, keepTidy, sortMail, dishes, laundry, groceries, drain, insurerCall),
    rounds = listOf(
      Round(
        id = "r-kettle",
        chore = kettle,
        status = RoundStatus.SUGGESTED,
        suggestedForMemberId = MIKA_ID,
        readySinceLabel = "ready since Tuesday",
        reasonHint = "You found this one easy last time",
      ),
      Round(
        id = "r-dentist",
        chore = dentist,
        status = RoundStatus.CLAIMED,
        claimedByMemberId = JO_ID,
        readySinceLabel = "ready since Monday",
      ),
      Round(
        id = "r-plants",
        chore = plants,
        status = RoundStatus.READY,
        readySinceLabel = "ready today",
      ),
      Round(
        id = "r-keep-tidy",
        chore = keepTidy,
        status = RoundStatus.READY,
        readySinceLabel = "ready when you are",
      ),
      Round(
        id = "r-mail",
        chore = sortMail,
        status = RoundStatus.READY,
        readySinceLabel = "ready since Thursday",
      ),
    ),
    contributions = listOf(
      Contribution(
        id = "c1",
        title = "Unload the dishwasher",
        kind = ChoreKind.PHYSICAL,
        pictogram = ChorePictogram.DISHES,
        weight = WeightSize.SMALL,
        contributorIds = listOf(MIKA_ID),
        daysAgo = 0,
        whenLabel = "Today, 8:20",
      ),
      Contribution(
        id = "c2",
        title = "Pick up groceries",
        kind = ChoreKind.PHYSICAL,
        pictogram = ChorePictogram.GROCERIES,
        weight = WeightSize.LARGE,
        contributorIds = listOf(MIKA_ID, JO_ID),
        daysAgo = 1,
        whenLabel = "Yesterday · together",
      ),
      Contribution(
        id = "c3",
        title = "Noticed kettle needs descaling",
        kind = ChoreKind.COGNITIVE,
        pictogram = ChorePictogram.KETTLE,
        weight = WeightSize.SMALL,
        contributorIds = listOf(MIKA_ID),
        daysAgo = 2,
        whenLabel = "Tuesday · noticed",
        origin = ContributionOrigin.NOTICED_ROUND,
      ),
      Contribution(
        id = "c4",
        title = "Sort the post",
        kind = ChoreKind.COGNITIVE,
        pictogram = ChorePictogram.MAIL,
        weight = WeightSize.MEDIUM,
        contributorIds = listOf(JO_ID),
        daysAgo = 1,
        whenLabel = "Yesterday",
      ),
      Contribution(
        id = "c5",
        title = "Fold clean laundry",
        kind = ChoreKind.PHYSICAL,
        pictogram = ChorePictogram.LAUNDRY,
        weight = WeightSize.SMALL,
        contributorIds = listOf(JO_ID),
        daysAgo = 3,
        whenLabel = "Monday",
      ),
      Contribution(
        id = "c6",
        title = "Clear the sink drain",
        kind = ChoreKind.PHYSICAL,
        pictogram = ChorePictogram.BIN,
        weight = WeightSize.MEDIUM,
        contributorIds = listOf(MIKA_ID),
        daysAgo = 4,
        whenLabel = "Sunday",
      ),
      Contribution(
        id = "c7",
        title = "Call the insurer",
        kind = ChoreKind.COGNITIVE,
        pictogram = ChorePictogram.MAIL,
        weight = WeightSize.LARGE,
        contributorIds = listOf(JO_ID),
        daysAgo = 11,
        whenLabel = "Last week",
      ),
    ),
    proposals = listOf(
      Proposal(
        id = "prop-1",
        kind = ProposalKind.STEPS,
        title = "Add a step to Descale the kettle",
        summary = "Jo suggested adding \"Wipe the base dry\" so the counter stays clean.",
        proposedByMemberId = JO_ID,
        expiresInDays = 5,
        choreId = kettle.id,
        proposedSteps = kettle.steps.map { it.label } + "Wipe the base dry",
      ),
      Proposal(
        id = "prop-2",
        kind = ProposalKind.WEIGHT,
        title = "Increase effort for Call the insurer",
        summary = "Mika suggested Medium → Large for phone-admin friction.",
        proposedByMemberId = MIKA_ID,
        expiresInDays = 6,
        choreId = insurerCall.id,
        proposedWeight = WeightSize.LARGE,
      ),
    ),
    activeInvitation = Invitation(
      id = "inv-1",
      choreName = "Fold clean laundry",
      pictogram = ChorePictogram.LAUNDRY,
      kind = ChoreKind.PHYSICAL,
      fromMemberId = JO_ID,
      estimatedMinutes = 15,
    ),
    sensoryProfile = SensoryProfile.CALM,
    notificationPreset = NotificationPreset.GENTLE_DIGEST,
  )
}
