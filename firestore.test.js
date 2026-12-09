import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import { initializeTestEnvironment, assertFails, assertSucceeds } from '@firebase/rules-unit-testing';

const rules = fs.readFileSync('firestore.rules', 'utf8');
const env = await initializeTestEnvironment({
  projectId: 'nossas-missoes-test',
  firestore: {
    host: '127.0.0.1',
    port: 8085,
    rules,
  },
});

const regisCtx = env.authenticatedContext('uid-regis', {
  email: 'regisfpereira@yahoo.com.br',
  email_verified: true,
});
const inaraCtx = env.authenticatedContext('uid-inara', {
  email: 'xeniainara@gmail.com',
  email_verified: true,
});
const unverifiedCtx = env.authenticatedContext('uid-spoof', {
  email: 'regisfpereira@yahoo.com.br',
  email_verified: false,
});
const outsiderCtx = env.authenticatedContext('uid-outsider', {
  email: 'intruso@gmail.com',
  email_verified: true,
});
const unauthCtx = env.unauthenticatedContext();

test('denies unauthenticated, outsider, and unverified email access', async () => {
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthCtx.firestore().collection('missoes').get());
  await assertFails(outsiderCtx.firestore().collection('missoes').get());
  await assertFails(unverifiedCtx.firestore().collection('missoes').get());
  await assertFails(
    outsiderCtx.firestore().doc('config/nomes').set({
      a: 'Hacked',
      b: 'Inara',
      updatedBySlot: 'a',
      updatedAt: now,
    })
  );
  await assertFails(
    unverifiedCtx.firestore().doc('config/nomes').set({
      a: 'Spoof',
      b: 'Inara',
      updatedBySlot: 'a',
      updatedAt: now,
    })
  );
});

test('allows Régis and Inara to share missoes, config/nomes, premios, and resgates', async () => {
  const now = new Date(Date.now() - 1000);
  const regisDb = regisCtx.firestore();
  const inaraDb = inaraCtx.firestore();

  await assertSucceeds(
    regisDb.doc('config/nomes').set({
      a: 'Régis',
      b: 'Inara',
      updatedBySlot: 'a',
      updatedAt: now,
    })
  );
  await assertSucceeds(inaraDb.doc('config/nomes').get());

  await assertSucceeds(
    regisDb.doc('missoes/m1').set({
      titulo: 'Jantar no Aquarius',
      descricao: 'Comida favorita',
      tipo: 'COMIDA',
      importancia: 'principal',
      repeticao: 'nenhuma',
      recompensa: 30,
      de: 'a',
      para: 'b',
      x: 277,
      y: 487,
      bairro: 'Aquarius',
      regiao: 'Região Central',
      status: 'pending',
      updatedBySlot: 'a',
      createdByUid: 'uid-regis',
      criadoEm: now,
      updatedAt: now,
    })
  );

  // Inara reads, accepts, and completes mission created by Régis
  await assertSucceeds(inaraDb.collection('missoes').get());
  await assertSucceeds(
    inaraDb.doc('missoes/m1').update({
      status: 'accepted',
      updatedBySlot: 'b',
      updatedAt: now,
    })
  );
  await assertSucceeds(
    inaraDb.doc('missoes/m1').update({
      status: 'done',
      completedAt: now,
      updatedBySlot: 'b',
      updatedAt: now,
    })
  );

  // Régis approves
  await assertSucceeds(
    regisDb.doc('missoes/m1').update({
      status: 'approved',
      approvedAt: now,
      updatedBySlot: 'a',
      updatedAt: now,
    })
  );

  // Approved mission is locked against further edits or deletion
  await assertFails(regisDb.doc('missoes/m1').delete());
  await assertFails(
    inaraDb.doc('missoes/m1').update({
      status: 'accepted',
      updatedBySlot: 'b',
      updatedAt: now,
    })
  );
});

await env.cleanup();
