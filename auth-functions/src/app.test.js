'use strict';

const { lambdaHandler } = require('./app');

function buildEvent(groups, clientId) {
    return {
        request: { groupConfiguration: { groupsToOverride: groups } },
        callerContext: { clientId },
        response: {},
    };
}

test('maps a single group to a scoped claim', (done) => {
    const event = buildEvent(['Admins'], 'abc123');
    lambdaHandler(event, {}, (err, result) => {
        expect(err).toBeNull();
        expect(result.response.claimsOverrideDetails.claimsToAddOrOverride.scope).toBe('Admins-abc123');
        done();
    });
});

test('maps multiple groups to space-separated scopes', (done) => {
    const event = buildEvent(['Admins', 'Moderators'], 'abc123');
    lambdaHandler(event, {}, (err, result) => {
        expect(err).toBeNull();
        expect(result.response.claimsOverrideDetails.claimsToAddOrOverride.scope).toBe('Admins-abc123 Moderators-abc123');
        done();
    });
});

test('produces empty scope string for no groups', (done) => {
    const event = buildEvent([], 'abc123');
    lambdaHandler(event, {}, (err, result) => {
        expect(err).toBeNull();
        expect(result.response.claimsOverrideDetails.claimsToAddOrOverride.scope).toBe('');
        done();
    });
});
