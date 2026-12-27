// Dedicated lease-only database role required. Do not reuse bee_command or postgres.
export function createLeaseRepository(pool) {
  if(typeof pool?.query!=='function')throw Error('invalid_lease_pool');
  return Object.freeze({
    async getSubscription(accountId){
      const {rows}=await pool.query('select account_id,plan_id,status,extract(epoch from paid_through)::bigint as paid_through from bee_private.subscriptions where account_id=$1',[accountId]);
      if(rows.length!==1)return null;
      const r=rows[0], paidThrough=Number(r.paid_through);
      if(r.account_id!==accountId||!Number.isSafeInteger(paidThrough))return null;
      return {accountId:r.account_id,planId:r.plan_id,status:r.status,paidThrough,revoked:r.status==='revoked'};
    },
    async getDevice(accountId,fingerprint){
      const {rows}=await pool.query('select account_id,fingerprint,public_spki,revoked_at from bee_private.devices where account_id=$1 and fingerprint=$2',[accountId,fingerprint]);
      if(rows.length!==1)return null;
      const r=rows[0];
      return {accountId:r.account_id,publicSpki:r.public_spki,revoked:r.revoked_at!==null};
    },
    async insertChallenge(c){
      const {rows}=await pool.query(`insert into bee_private.device_challenges(id,account_id,fingerprint,nonce,expires_at)
        select $1,account_id,fingerprint,$4,to_timestamp($5) from bee_private.devices
        where account_id=$2 and fingerprint=$3 and revoked_at is null
        returning id`,[c.id,c.accountId,c.fingerprint,c.nonce,c.expiresAt]);
      if(rows.length!==1)throw Error('device_not_registered');
    },
    async getChallenge(id){
      const {rows}=await pool.query('select id,account_id,fingerprint,nonce,extract(epoch from expires_at)::bigint as expires_at from bee_private.device_challenges where id=$1 and expires_at>statement_timestamp()',[id]);
      if(rows.length!==1)return null;
      const r=rows[0];
      return {id:r.id,accountId:r.account_id,fingerprint:r.fingerprint,nonce:r.nonce,expiresAt:Number(r.expires_at)};
    },
    async consumeChallenge(c,at){
      const {rows}=await pool.query(`delete from bee_private.device_challenges c using bee_private.devices d
        where c.id=$1 and c.account_id=$2 and c.fingerprint=$3 and c.nonce=$4
          and c.expires_at=to_timestamp($5) and c.expires_at>greatest(statement_timestamp(),to_timestamp($6))
          and d.account_id=c.account_id and d.fingerprint=c.fingerprint and d.revoked_at is null
        returning c.id`,[c.id,c.accountId,c.fingerprint,c.nonce,c.expiresAt,at]);
      return rows.length===1;
    },
  });
}
