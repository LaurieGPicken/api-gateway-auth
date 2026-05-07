'use strict';

// Set env vars before module load so jwtOptions picks them up
process.env.JWKS_URI = 'https://test.example.com/.well-known/jwks.json';
process.env.TOKEN_ISSUER = 'https://test.example.com/';
process.env.AUDIENCE = 'test-audience';

// Mock jwks-rsa: factory returns an object with a callback-style getSigningKey
const mockGetSigningKey = jest.fn();
jest.mock('jwks-rsa', () => jest.fn(() => ({ getSigningKey: mockGetSigningKey })));

// Mock jsonwebtoken
jest.mock('jsonwebtoken', () => ({
    decode: jest.fn(),
    verify: jest.fn(),
}));

const lib = require('./lib');
const jwt = require('jsonwebtoken');

// ── getPolicyDocument ──────────────────────────────────────────────────────────

describe('getPolicyDocument', () => {
    // getPolicyDocument is not exported directly; test it via authenticate's output
    // but we can verify the structure returned by authenticate for Allow/Deny.
    // We test it indirectly below in the authenticate tests.
});

// ── getToken ──────────────────────────────────────────────────────────────────

describe('getToken (via authenticate edge cases)', () => {
    test('throws when event type is not TOKEN', () => {
        expect(() => lib.authenticate({ type: 'REQUEST', authorizationToken: 'Bearer tok' }))
            .toThrow('Expected "event.type" parameter to have value "TOKEN"');
    });

    test('throws when authorizationToken is missing', () => {
        expect(() => lib.authenticate({ type: 'TOKEN' }))
            .toThrow('Expected "event.authorizationToken" parameter to be set');
    });

    test('throws when token does not start with Bearer', () => {
        expect(() => lib.authenticate({ type: 'TOKEN', authorizationToken: 'Basic abc' }))
            .toThrow('does not match "Bearer .*"');
    });

    test('throws when JWT header has no kid', () => {
        jwt.decode.mockReturnValue({ header: {}, payload: {} });
        expect(() => lib.authenticate({ type: 'TOKEN', authorizationToken: 'Bearer tok' }))
            .toThrow('invalid token');
    });
});

// ── authenticate ─────────────────────────────────────────────────────────────

describe('authenticate', () => {
    const validEvent = {
        type: 'TOKEN',
        authorizationToken: 'Bearer valid.jwt.token',
        methodArn: 'arn:aws:execute-api:us-east-1:123:api/stage/GET/resource',
    };

    beforeEach(() => {
        jwt.decode.mockReturnValue({ header: { kid: 'key-id-1' } });
    });

    afterEach(() => {
        jest.clearAllMocks();
    });

    test('returns Allow policy with principalId and scope on valid JWT', async () => {
        mockGetSigningKey.mockImplementation((kid, cb) => {
            cb(null, { publicKey: 'test-public-key' });
        });
        jwt.verify.mockReturnValue({ sub: 'user|123', scope: 'read:api' });

        const result = await lib.authenticate(validEvent);

        expect(result.principalId).toBe('user|123');
        expect(result.policyDocument.Statement[0].Effect).toBe('Allow');
        expect(result.policyDocument.Statement[0].Resource).toBe(validEvent.methodArn);
        expect(result.context.scope).toBe('read:api');
    });

    test('rejects when getSigningKey returns an error', async () => {
        mockGetSigningKey.mockImplementation((kid, cb) => {
            cb(new Error('Key not found'));
        });

        await expect(lib.authenticate(validEvent)).rejects.toThrow('Key not found');
    });

    test('rejects when jwt.verify throws', async () => {
        mockGetSigningKey.mockImplementation((kid, cb) => {
            cb(null, { publicKey: 'test-public-key' });
        });
        jwt.verify.mockImplementation(() => { throw new Error('invalid signature'); });

        await expect(lib.authenticate(validEvent)).rejects.toThrow('invalid signature');
    });
});
