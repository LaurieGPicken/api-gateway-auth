'use strict';

jest.mock('./lib');

const lib = require('./lib');
const { handler } = require('./index');

afterEach(() => {
    jest.clearAllMocks();
});

test('returns auth result when lib.authenticate resolves', async () => {
    const authResult = { principalId: 'user|123', policyDocument: {} };
    lib.authenticate.mockResolvedValue(authResult);

    const ctx = { fail: jest.fn() };
    const result = await handler({ type: 'TOKEN', authorizationToken: 'Bearer tok' }, ctx, jest.fn());

    expect(result).toEqual(authResult);
    expect(ctx.fail).not.toHaveBeenCalled();
});

test('calls context.fail with Unauthorized when lib.authenticate rejects', async () => {
    lib.authenticate.mockRejectedValue(new Error('bad token'));

    const ctx = { fail: jest.fn() };
    await handler({ type: 'TOKEN', authorizationToken: 'Bearer bad' }, ctx, jest.fn());

    expect(ctx.fail).toHaveBeenCalledWith('Unauthorized');
});
