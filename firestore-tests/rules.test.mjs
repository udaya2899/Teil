import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
import { after, before, beforeEach, describe, test } from 'node:test';
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
} from '@firebase/rules-unit-testing';
import {
  deleteDoc,
  doc,
  getDoc,
  getDocs,
  collection,
  setDoc,
  updateDoc,
} from 'firebase/firestore';

const __dirname = dirname(fileURLToPath(import.meta.url));
const RULES_PATH = resolve(__dirname, '../firestore.rules');
const PROJECT_ID = 'demo-teil';

const HOUSEHOLD_ID = 'hh-1';
const INVITE_CODE = 'TEIL-INVITE-1234';
const NOW = 1_760_000_000_000;
const DAY_MS = 86_400_000;

const ALICE = 'alice-uid';
const BOB = 'bob-uid';
const CAROL = 'carol-uid';
const OUTSIDER = 'outsider-uid';

function householdDocData(overrides = {}) {
  return {
    name: 'Our Home',
    paused: false,
    pausedSinceEpochMs: 0,
    memberUids: [ALICE],
    inviteCode: INVITE_CODE,
    createdAtEpochMs: NOW,
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function memberDocData(uid, overrides = {}) {
  return {
    uid,
    name: uid === ALICE ? 'Alice' : 'Bob',
    colorSlot: uid === ALICE ? 'ORANGE' : 'LILAC',
    shareRatio: 0.5,
    capacity: 'FULL',
    capacityChangedAtEpochMs: NOW,
    sensoryProfile: 'CALM',
    hardLimitChoreIds: [],
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function privateCostsDocData(overrides = {}) {
  return {
    costsByChoreId: { 'chore-1': 'HARD' },
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function choreDocData(id = 'chore-1', createdByUid = ALICE, overrides = {}) {
  return {
    id,
    name: 'Empty the dishwasher',
    kind: 'PHYSICAL',
    pictogram: 'DISHES',
    weight: 'SMALL',
    estimatedMinutes: 5,
    intervalDays: 2,
    asNeeded: false,
    steps: ['Put away clean mugs and plates', 'Load cups from counter'],
    archived: false,
    createdByUid,
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function roundDocData(id = 'round-1', choreId = 'chore-1', overrides = {}) {
  return {
    id,
    choreId,
    status: 'READY',
    claimedByUid: '',
    completedStepIndices: [],
    passedByUids: [],
    readySinceLabel: 'ready today',
    readySinceEpochMs: NOW,
    invitedTogetherByUid: '',
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function contributionDocData(id = 'contrib-1', authorUid = ALICE, overrides = {}) {
  return {
    id,
    choreId: 'chore-1',
    title: 'Empty the dishwasher',
    kind: 'PHYSICAL',
    pictogram: 'DISHES',
    weight: 'SMALL',
    contributorUids: [authorUid],
    authorUid,
    completedAtEpochMs: NOW,
    isNoticing: false,
    ...overrides,
  };
}

function legacyProposalDocData(id = 'prop-legacy', proposedByUid = ALICE, overrides = {}) {
  return {
    id,
    choreId: 'chore-1',
    title: 'Shorten dishwasher steps',
    summary: 'Drop the second step',
    proposedByUid,
    proposedSteps: ['Put away clean mugs and plates'],
    expiresAtEpochMs: NOW + 7 * DAY_MS,
    status: 'OPEN',
    resolvedByUid: '',
    createdAtEpochMs: NOW,
    updatedAtEpochMs: NOW,
    ...overrides,
  };
}

function proposalDocData(id = 'prop-1', proposedByUid = ALICE, overrides = {}) {
  return {
    ...legacyProposalDocData(id, proposedByUid),
    changesSteps: true,
    proposedWeight: 'MEDIUM',
    proposedIntervalDays: 3,
    ...overrides,
  };
}

/** @type {import('@firebase/rules-unit-testing').RulesTestEnvironment} */
let testEnv;

function dbFor(uid) {
  return uid
    ? testEnv.authenticatedContext(uid).firestore()
    : testEnv.unauthenticatedContext().firestore();
}

function hhRef(db, householdId = HOUSEHOLD_ID) {
  return doc(db, 'households', householdId);
}

function subRef(db, subcollection, docId, householdId = HOUSEHOLD_ID) {
  return doc(db, 'households', householdId, subcollection, docId);
}

async function seedHousehold(memberUids = [ALICE, BOB], householdOverrides = {}) {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await setDoc(hhRef(db), householdDocData({ memberUids, ...householdOverrides }));
    for (const uid of memberUids) {
      await setDoc(subRef(db, 'members', uid), memberDocData(uid));
    }
  });
}

before(async () => {
  const rules = readFileSync(RULES_PATH, 'utf8');
  const firestore = process.env.FIRESTORE_EMULATOR_HOST
    ? { rules }
    : { rules, host: '127.0.0.1', port: 8080 };
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore,
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

describe('Unauthenticated access', () => {
  test('denies read and write across household, all subcollections, and unknown collections', async () => {
    await seedHousehold([ALICE, BOB]);
    await testEnv.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(subRef(db, 'privateCosts', ALICE), privateCostsDocData());
      await setDoc(subRef(db, 'chores', 'chore-1'), choreDocData());
      await setDoc(subRef(db, 'rounds', 'round-1'), roundDocData());
      await setDoc(subRef(db, 'contributions', 'contrib-1'), contributionDocData());
      await setDoc(subRef(db, 'proposals', 'prop-1'), proposalDocData());
    });

    const anon = dbFor(null);
    await assertFails(getDoc(hhRef(anon)));
    await assertFails(setDoc(hhRef(anon, 'hh-new'), householdDocData()));
    await assertFails(updateDoc(hhRef(anon), { name: 'Hacked' }));
    await assertFails(deleteDoc(hhRef(anon)));

    const subcollections = [
      ['members', ALICE, memberDocData('anon')],
      ['privateCosts', ALICE, privateCostsDocData()],
      ['chores', 'chore-1', choreDocData('chore-2', 'anon')],
      ['rounds', 'round-1', roundDocData('round-2')],
      ['contributions', 'contrib-1', contributionDocData('contrib-2', 'anon')],
      ['proposals', 'prop-1', proposalDocData('prop-2', 'anon')],
    ];

    for (const [colName, docId, payload] of subcollections) {
      await assertFails(getDoc(subRef(anon, colName, docId)));
      await assertFails(getDocs(collection(anon, 'households', HOUSEHOLD_ID, colName)));
      await assertFails(setDoc(subRef(anon, colName, `${docId}-new`), payload));
      await assertFails(updateDoc(subRef(anon, colName, docId), { updatedAtEpochMs: NOW + 1 }));
      await assertFails(deleteDoc(subRef(anon, colName, docId)));
    }

    await assertFails(getDoc(doc(anon, 'other', 'doc-1')));
    await assertFails(setDoc(doc(anon, 'other', 'doc-1'), { x: 1 }));
  });
});

describe('Household isolation', () => {
  test('denies non-member read and write on household and all subcollections', async () => {
    await seedHousehold([ALICE, BOB]);
    await testEnv.withSecurityRulesDisabled(async (context) => {
      const db = context.firestore();
      await setDoc(subRef(db, 'privateCosts', ALICE), privateCostsDocData());
      await setDoc(subRef(db, 'chores', 'chore-1'), choreDocData());
      await setDoc(subRef(db, 'rounds', 'round-1'), roundDocData());
      await setDoc(subRef(db, 'contributions', 'contrib-1'), contributionDocData());
      await setDoc(subRef(db, 'proposals', 'prop-1'), proposalDocData());
    });

    const outsider = dbFor(OUTSIDER);
    await assertFails(getDoc(hhRef(outsider)));
    await assertFails(updateDoc(hhRef(outsider), { name: 'Intrude', updatedAtEpochMs: NOW + 1 }));
    await assertFails(deleteDoc(hhRef(outsider)));

    const subcollections = [
      ['members', ALICE, memberDocData(OUTSIDER)],
      ['privateCosts', ALICE, privateCostsDocData()],
      ['chores', 'chore-1', choreDocData('chore-2', OUTSIDER)],
      ['rounds', 'round-1', roundDocData('round-2')],
      ['contributions', 'contrib-1', contributionDocData('contrib-2', OUTSIDER)],
      ['proposals', 'prop-1', proposalDocData('prop-2', OUTSIDER)],
    ];

    for (const [colName, docId, payload] of subcollections) {
      await assertFails(getDoc(subRef(outsider, colName, docId)));
      await assertFails(getDocs(collection(outsider, 'households', HOUSEHOLD_ID, colName)));
      await assertFails(setDoc(subRef(outsider, colName, `${docId}-new`), payload));
      await assertFails(updateDoc(subRef(outsider, colName, docId), { updatedAtEpochMs: NOW + 1 }));
      await assertFails(deleteDoc(subRef(outsider, colName, docId)));
    }
  });
});

describe('Household create rules', () => {
  test('allows creating a valid 1-member unpaused household', async () => {
    const alice = dbFor(ALICE);
    await assertSucceeds(setDoc(hhRef(alice, 'hh-a'), householdDocData({ memberUids: [ALICE] })));
    await assertSucceeds(
      setDoc(
        hhRef(alice, 'hh-b'),
        householdDocData({ memberUids: [ALICE], lastJoinCode: '' }),
      ),
    );
  });

  test('denies paused=true, >1 member, wrong creator, or non-empty lastJoinCode on create', async () => {
    const alice = dbFor(ALICE);
    await assertFails(
      setDoc(hhRef(alice, 'hh-paused'), householdDocData({ memberUids: [ALICE], paused: true })),
    );
    await assertFails(
      setDoc(hhRef(alice, 'hh-multi'), householdDocData({ memberUids: [ALICE, BOB] })),
    );
    await assertFails(
      setDoc(hhRef(alice, 'hh-other'), householdDocData({ memberUids: [BOB] })),
    );
    await assertFails(
      setDoc(
        hhRef(alice, 'hh-code'),
        householdDocData({ memberUids: [ALICE], lastJoinCode: INVITE_CODE }),
      ),
    );
  });

  test('denies deleting a household even by a member', async () => {
    await seedHousehold([ALICE]);
    await assertFails(deleteDoc(hhRef(dbFor(ALICE))));
  });
});

describe('QR invite join', () => {
  test('allows valid join with matching inviteCode in lastJoinCode', async () => {
    await seedHousehold([ALICE]);
    const bob = dbFor(BOB);
    await assertSucceeds(
      updateDoc(hhRef(bob), {
        memberUids: [ALICE, BOB],
        lastJoinCode: INVITE_CODE,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    const snap = await getDoc(hhRef(bob));
    if (!snap.exists()) {
      throw new Error('Expected joined household to be readable by new member');
    }
  });

  test('denies join with wrong lastJoinCode', async () => {
    await seedHousehold([ALICE]);
    const bob = dbFor(BOB);
    await assertFails(
      updateDoc(hhRef(bob), {
        memberUids: [ALICE, BOB],
        lastJoinCode: 'WRONG-CODE-9999',
        updatedAtEpochMs: NOW + 1000,
      }),
    );
  });

  test('denies replay join after lastJoinCode equals inviteCode', async () => {
    await seedHousehold([ALICE, BOB], { lastJoinCode: INVITE_CODE });
    const carol = dbFor(CAROL);
    await assertFails(
      updateDoc(hhRef(carol), {
        memberUids: [ALICE, BOB, CAROL],
        lastJoinCode: INVITE_CODE,
        updatedAtEpochMs: NOW + 2000,
      }),
    );
  });

  test('denies touching unauthorized field during QR join', async () => {
    await seedHousehold([ALICE]);
    const bob = dbFor(BOB);
    await assertFails(
      updateDoc(hhRef(bob), {
        name: 'Hijacked Name',
        memberUids: [ALICE, BOB],
        lastJoinCode: INVITE_CODE,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
  });
});

describe('privateCosts strict privacy', () => {
  test('allows owner read, create, update, and delete', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const ref = subRef(alice, 'privateCosts', ALICE);

    await assertSucceeds(setDoc(ref, privateCostsDocData()));
    await assertSucceeds(getDoc(ref));
    await assertSucceeds(
      updateDoc(ref, {
        costsByChoreId: { 'chore-1': 'EASY' },
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertSucceeds(deleteDoc(ref));
  });

  test('denies partner read, create, update, and delete', async () => {
    await seedHousehold([ALICE, BOB]);
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(subRef(context.firestore(), 'privateCosts', ALICE), privateCostsDocData());
    });

    const bob = dbFor(BOB);
    const aliceCostsRef = subRef(bob, 'privateCosts', ALICE);
    await assertFails(getDoc(aliceCostsRef));
    await assertFails(setDoc(aliceCostsRef, privateCostsDocData({ updatedAtEpochMs: NOW + 1 })));
    await assertFails(
      updateDoc(aliceCostsRef, {
        costsByChoreId: { 'chore-1': 'EASY' },
        updatedAtEpochMs: NOW + 1,
      }),
    );
    await assertFails(deleteDoc(aliceCostsRef));
  });
});

describe('contributions rules', () => {
  test('allows author create, update, and delete', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const ref = subRef(alice, 'contributions', 'contrib-1');

    await assertSucceeds(
      setDoc(
        ref,
        contributionDocData('contrib-1', ALICE, { contributorUids: [ALICE, BOB] }),
      ),
    );
    await assertSucceeds(updateDoc(ref, { title: 'Updated title' }));
    await assertSucceeds(deleteDoc(ref));
  });

  test('denies partner update and delete of another member contribution', async () => {
    await seedHousehold([ALICE, BOB]);
    const aliceRef = subRef(dbFor(ALICE), 'contributions', 'contrib-1');
    await assertSucceeds(
      setDoc(
        aliceRef,
        contributionDocData('contrib-1', ALICE, { contributorUids: [ALICE, BOB] }),
      ),
    );

    const bobRef = subRef(dbFor(BOB), 'contributions', 'contrib-1');
    await assertFails(updateDoc(bobRef, { title: 'Partner edit' }));
    await assertFails(deleteDoc(bobRef));
  });

  test('denies create with mismatched authorUid or missing authorUid in contributorUids', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);

    await assertFails(
      setDoc(
        subRef(alice, 'contributions', 'contrib-mismatch'),
        contributionDocData('contrib-mismatch', BOB, { contributorUids: [ALICE, BOB] }),
      ),
    );
    await assertFails(
      setDoc(
        subRef(alice, 'contributions', 'contrib-missing'),
        contributionDocData('contrib-missing', ALICE, { contributorUids: [BOB] }),
      ),
    );
  });
});

describe('chores rules', () => {
  test('allows member create, update, and archive; denies changing createdByUid and hard delete', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const bob = dbFor(BOB);
    const aliceChoreRef = subRef(alice, 'chores', 'chore-1');
    const bobChoreRef = subRef(bob, 'chores', 'chore-1');

    await assertSucceeds(setDoc(aliceChoreRef, choreDocData('chore-1', ALICE)));
    await assertSucceeds(
      updateDoc(bobChoreRef, {
        name: 'Empty dishwasher fast',
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertSucceeds(
      updateDoc(bobChoreRef, {
        archived: true,
        updatedAtEpochMs: NOW + 2000,
      }),
    );
    await assertFails(
      updateDoc(bobChoreRef, {
        createdByUid: BOB,
        updatedAtEpochMs: NOW + 3000,
      }),
    );
    await assertFails(deleteDoc(aliceChoreRef));
  });
});

describe('rounds rules', () => {
  test('allows member create, update, and delete; denies mutating choreId on update', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const bob = dbFor(BOB);
    const aliceRoundRef = subRef(alice, 'rounds', 'round-1');
    const bobRoundRef = subRef(bob, 'rounds', 'round-1');

    await assertSucceeds(setDoc(aliceRoundRef, roundDocData('round-1', 'chore-1')));
    await assertSucceeds(
      updateDoc(bobRoundRef, {
        status: 'CLAIMED',
        claimedByUid: BOB,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertFails(
      updateDoc(bobRoundRef, {
        choreId: 'chore-other',
        updatedAtEpochMs: NOW + 2000,
      }),
    );
    await assertSucceeds(deleteDoc(bobRoundRef));
  });
});

describe('proposals rules', () => {
  test('allows creating OPEN proposal with new optional fields', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    await assertSucceeds(
      setDoc(
        subRef(alice, 'proposals', 'prop-1'),
        proposalDocData('prop-1', ALICE, {
          proposedWeight: 'LARGE',
          proposedIntervalDays: 7,
          changesSteps: false,
        }),
      ),
    );
    await assertSucceeds(
      setDoc(
        subRef(alice, 'proposals', 'prop-unset'),
        proposalDocData('prop-unset', ALICE, {
          proposedWeight: '',
          proposedIntervalDays: -1,
          changesSteps: false,
        }),
      ),
    );
  });

  test('rejects invalid proposedWeight, proposedIntervalDays, and changesSteps values', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const invalidCases = [
      ['prop-w-huge', { proposedWeight: 'HUGE' }],
      ['prop-w-null', { proposedWeight: null }],
      ['prop-i-neg2', { proposedIntervalDays: -2 }],
      ['prop-i-366', { proposedIntervalDays: 366 }],
      ['prop-i-null', { proposedIntervalDays: null }],
      ['prop-cs-str', { changesSteps: 'true' }],
      ['prop-cs-null', { changesSteps: null }],
    ];

    for (const [id, override] of invalidCases) {
      await assertFails(
        setDoc(subRef(alice, 'proposals', id), proposalDocData(id, ALICE, override)),
      );
    }
  });

  test('legacy 11-field proposal doc can be read and resolved to AGREED by partner', async () => {
    await seedHousehold([ALICE, BOB]);
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(
        subRef(context.firestore(), 'proposals', 'prop-legacy'),
        legacyProposalDocData('prop-legacy', ALICE),
      );
    });

    const bobRef = subRef(dbFor(BOB), 'proposals', 'prop-legacy');
    await assertSucceeds(getDoc(bobRef));
    await assertSucceeds(
      updateDoc(bobRef, {
        status: 'AGREED',
        resolvedByUid: BOB,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
  });

  test('proposer cannot self-AGREED, can DISMISSED (withdraw)', async () => {
    await seedHousehold([ALICE, BOB]);
    const aliceRef = subRef(dbFor(ALICE), 'proposals', 'prop-1');
    await assertSucceeds(setDoc(aliceRef, proposalDocData('prop-1', ALICE)));

    await assertFails(
      updateDoc(aliceRef, {
        status: 'AGREED',
        resolvedByUid: ALICE,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertSucceeds(
      updateDoc(aliceRef, {
        status: 'DISMISSED',
        resolvedByUid: ALICE,
        updatedAtEpochMs: NOW + 2000,
      }),
    );
  });

  test('partner can AGREED and DISMISSED, and cannot modify payload while agreeing', async () => {
    await seedHousehold([ALICE, BOB]);
    const alice = dbFor(ALICE);
    const bob = dbFor(BOB);

    await assertSucceeds(setDoc(subRef(alice, 'proposals', 'prop-agree'), proposalDocData('prop-agree', ALICE)));
    await assertSucceeds(setDoc(subRef(alice, 'proposals', 'prop-dismiss'), proposalDocData('prop-dismiss', ALICE)));

    await assertFails(
      updateDoc(subRef(bob, 'proposals', 'prop-agree'), {
        title: 'Tampered title',
        status: 'AGREED',
        resolvedByUid: BOB,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertSucceeds(
      updateDoc(subRef(bob, 'proposals', 'prop-agree'), {
        status: 'AGREED',
        resolvedByUid: BOB,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertSucceeds(
      updateDoc(subRef(bob, 'proposals', 'prop-dismiss'), {
        status: 'DISMISSED',
        resolvedByUid: BOB,
        updatedAtEpochMs: NOW + 1000,
      }),
    );
  });
});

describe('Member self-removal (leave household)', () => {
  test('member can delete own privateCosts and members doc, then remove self from memberUids', async () => {
    await seedHousehold([ALICE, BOB]);
    await testEnv.withSecurityRulesDisabled(async (context) => {
      await setDoc(subRef(context.firestore(), 'privateCosts', BOB), privateCostsDocData());
    });

    const bob = dbFor(BOB);
    await assertSucceeds(deleteDoc(subRef(bob, 'privateCosts', BOB)));
    await assertSucceeds(deleteDoc(subRef(bob, 'members', BOB)));
    await assertSucceeds(
      updateDoc(hhRef(bob), {
        memberUids: [ALICE],
        updatedAtEpochMs: NOW + 1000,
      }),
    );
    await assertFails(getDoc(hhRef(bob)));
  });

  test('member cannot remove another member or empty memberUids', async () => {
    await seedHousehold([ALICE, BOB]);
    const bob = dbFor(BOB);

    await assertFails(
      updateDoc(hhRef(bob), {
        memberUids: [BOB],
        updatedAtEpochMs: NOW + 1000,
      }),
    );

    await testEnv.clearFirestore();
    await seedHousehold([ALICE]);
    const alice = dbFor(ALICE);
    await assertFails(
      updateDoc(hhRef(alice), {
        memberUids: [],
        updatedAtEpochMs: NOW + 1000,
      }),
    );
  });
});
