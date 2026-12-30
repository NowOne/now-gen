const queries=require('../../ui/runtime/src/data/operations.json')
module.exports=()=>({gql:{query:Object.fromEntries(Object.entries(queries).map(([operationName,query])=>[operationName,{operationName,query}]))}})
